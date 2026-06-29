# Domain Model

The project uses **Domain-Driven Design (DDD)** building blocks: Aggregates, Value Objects, Domain Events, Application Services.

## Aggregate

Aggregates encapsulate business activities that require validation and consistency. Only the aggregate root is referenced externally; all state changes go through named business methods.

```java
@AllArgsConstructor
class Device {
    final String deviceId;
    final List<DomainEvent> events;
    private Ownership ownership;
    private Location location;
    private OpeningHours openingHours;
    private Settings settings;

    static Device newDevice(String deviceId) {
        return new Device(
            deviceId,
            new ArrayList<>(),
            Ownership.unowned(),
            null,
            OpeningHours.alwaysOpened(),
            Settings.defaultSettings()
        );
    }

    void assignTo(Ownership ownership) {
        Objects.requireNonNull(ownership);
        if (!Objects.equals(this.ownership, ownership)) {
            this.ownership = ownership;
            events.add(new OwnershipUpdated(deviceId, ownership));
            if (ownership.isUnowned()) {
                resetToDefaults();
            }
        }
    }

    void updateSettings(Settings settings) {
        Objects.requireNonNull(settings);
        Settings merged = this.settings.merge(settings);
        if (!Objects.equals(this.settings, merged)) {
            this.settings = merged;
            events.add(new SettingsUpdated(deviceId, this.settings));
        }
    }

    DeviceConfiguration toDeviceConfiguration() {
        Violations violations = checkViolations();
        Visibility visibility = Visibility.basedOn(
            violations.isValid() && settings.isPublicAccess(),
            settings.isShowOnMap()
        );
        return new DeviceConfiguration(
            deviceId, ownership, location,
            openingHours, settings, violations, visibility
        );
    }

    private Violations checkViolations() {
        return Violations.builder()
            .operatorNotAssigned(ownership.operator() == null)
            .providerNotAssigned(ownership.provider() == null)
            .locationMissing(location == null)
            .showOnMapButMissingLocation(settings.isShowOnMap() && location == null)
            .showOnMapButNoPublicAccess(settings.isShowOnMap() && !settings.isPublicAccess())
            .build();
    }
}
```

**How to implement:**
- Aggregate is package-private, no `Aggregate` suffix
- Constructor accepts all fields except events
- Static factory method for creation
- Command methods check idempotency (`!Objects.equals`) before modifying state
- Events accumulated in-memory, drained by repository on `save()`
- Snapshot method (`toDeviceConfiguration()`) for read access
- Business rules as private methods

### Aggregate with State Machine — InstallationProcess

```java
@AllArgsConstructor
class InstallationProcess {
    final String workOrderId;
    final List<DomainEvent> events;
    private InstallationStatus status;
    private Installer installer;
    private String deviceId;
    private BootNotification bootNotification;
    private boolean bootConfirmed;
    private GpsCoordinates gpsCoordinates;
    private boolean satFormCompleted;
    private Instant createdAt;
    private Instant assignedAt;
    private Instant completedAt;

    static InstallationProcess newInstallation(String workOrderId) {
        var process = new InstallationProcess(
            workOrderId, new ArrayList<>(),
            PENDING, null, null, null, false,
            null, false,
            Instant.now(), null, null
        );
        process.events.add(new InstallationCreated(workOrderId));
        return process;
    }

    void selfAssign(Installer installer) {
        requireNonNull(installer);
        ensure(status == PENDING, "Can only self-assign to PENDING");
        if (!Objects.equals(this.installer, installer)) {
            this.installer = installer;
            this.status = ASSIGNED;
            this.assignedAt = Instant.now();
            events.add(new InstallerAssigned(workOrderId, installer));
        }
    }

    void assignDevice(String deviceId) {
        requireNonNull(deviceId);
        ensureNotCompleted("Cannot assign device to completed installation");
        ensureInstallerAssigned("Must assign installer first");
        if (!Objects.equals(this.deviceId, deviceId)) {
            this.deviceId = deviceId;
            this.bootNotification = null;
            this.bootConfirmed = false;
            if (this.status == ASSIGNED) this.status = IN_PROGRESS;
            events.add(new DeviceAssigned(workOrderId, deviceId));
        }
    }

    void receiveBootNotification(BootNotification notification) {
        requireNonNull(notification);
        ensureNotCompleted("Cannot receive boot notification on completed installation");
        ensureDeviceAssigned("No device assigned");
        this.bootNotification = notification;
        events.add(new BootNotificationReceived(workOrderId, notification));
        if (deviceId.equals(notification.deviceId())) {
            this.bootConfirmed = true;
            events.add(new BootConfirmed(workOrderId, deviceId));
        }
    }

    void finalize() {
        ensureNotCompleted("Installation already completed");
        ensureInstallerAssigned("No installer assigned");
        ensureDeviceAssigned("No device assigned");
        ensure(bootConfirmed, "Boot notification not confirmed");
        ensure(gpsCoordinates != null, "GPS coordinates not captured");
        ensure(satFormCompleted, "SAT form not completed");
        this.status = COMPLETED;
        this.completedAt = Instant.now();
        events.add(new InstallationCompleted(workOrderId));
    }

    InstallationDetails toInstallationDetails() {
        return new InstallationDetails(workOrderId, status, installer, deviceId,
            bootNotification, bootConfirmed,
            gpsCoordinates, satFormCompleted,
            createdAt, assignedAt, completedAt);
    }
}
```

InstallationProcess extends the aggregate pattern with an explicit **state machine**:

```
PENDING → selfAssign() → ASSIGNED → assignDevice() → IN_PROGRESS → finalize() → COMPLETED
```

**Additional rules:**
- `reassignInstaller()` allows manager reassignment from any non-completed state
- `receiveBootNotification()` auto-confirms when notification deviceId matches assigned deviceId
- Reassigning a device resets boot notification and confirmation
- Finalization requires: installer assigned + device assigned + boot confirmed + GPS captured + SAT completed

## Value Object

Value Objects are immutable records. They encapsulate concepts with no identity.

```java
public record Ownership(String operator, String provider) {

    public static Ownership unowned() {
        return new Ownership(null, null);
    }

    @JsonIgnore
    public boolean isUnowned() { return operator == null && provider == null; }
}
```

**How to implement:**
- Use `record` for immutability (`equals`/`hashCode`/`toString` free)
- Static factories for meaningful construction
- `@JsonIgnore` for derived booleans
- Keep small and focused on one concept

## Domain Event

Domain events capture what happened in the aggregate, enabling event-driven communication.

```java
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME)
@JsonSubTypes({
    @JsonSubTypes.Type(value = OwnershipUpdated.class, name = "OwnershipUpdated_v2"),
    @JsonSubTypes.Type(value = LegacyEvents.OwnershipUpdatedV1.class, name = "OwnershipUpdated_v1"),
    @JsonSubTypes.Type(value = LocationUpdated.class, name = "LocationUpdated_v1"),
    @JsonSubTypes.Type(value = OpeningHoursUpdated.class, name = "OpeningHoursUpdated_v1"),
    @JsonSubTypes.Type(value = SettingsUpdated.class, name = "SettingsUpdated_v1"),
})
public interface DomainEvent { }

class LegacyEvents {
    public record OwnershipUpdatedV1(
            String deviceId, String operator, String provider
    ) implements LegacyDomainEvent {
        @Override
        public OwnershipUpdated normalise() {
            return new OwnershipUpdated(deviceId, new Ownership(operator, provider));
        }
    }
}
```

**How to implement:**
- Sealed interface or plain interface with records
- `@JsonTypeInfo` + `@JsonSubTypes` for polymorphic serialization
- Include version in type name if event schema evolves (e.g., `OwnershipUpdated_v2`)
- Legacy events implement `LegacyDomainEvent` with `normalise()` method

## Best practices

- Aggregates enforce business invariants on every state change
- Value objects are immutable and self-validating
- Events are facts — past tense names, immutable
- Snapshot methods create read-only representations; aggregate never exposes mutable internals
- Events are drained and published by the repository, not by the aggregate

## What to avoid / NOGO

- No setters on aggregates — use named business methods
- No business logic outside the aggregate (no anemic domain model)
- No `@Entity` or JPA annotations on domain objects
- No direct exposure of the aggregate to controllers — use snapshots/DTOs
