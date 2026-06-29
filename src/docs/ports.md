# Ports (Hexagonal Architecture)

The project uses **ports and adapters** (hexagonal architecture). Ports are interfaces in the domain/context package; adapters implement them. Dependencies point inward: adapters -> ports -> domain model.

## Primary Ports (Driving)

### Repository Port

The repository interface defines domain-oriented persistence operations. Implementations are adapters.

```java
// In devices.configuration.device package
interface DeviceRepository {
    Optional<Device> get(String deviceId);
    void save(Device device);
}

// In devices.configuration.installation package
interface InstallationRepository {
    Optional<InstallationProcess> get(String workOrderId);
    void save(InstallationProcess installation);
}
```

**How to implement:**
- Interface lives in the context package alongside the aggregate
- Methods accept and return domain types (aggregates, value objects)
- No persistence technology (JPA, JSON, etc.) appears in the interface signature

### Service Port

Application services are the primary API for adapters to interact with the domain.

```java
@Service
@Transactional
public class DeviceService {

    private final DeviceRepository repository;

    public DeviceService(DeviceRepository repository) {
        this.repository = repository;
    }

    public DeviceConfiguration getDevice(String deviceId) {
        return repository.get(deviceId)
            .map(Device::toDeviceConfiguration)
            .orElse(null);
    }

    public DeviceConfiguration updateDevice(UpdateDevice command) {
        Device device = repository.get(command.deviceId())
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        command.apply(device);
        repository.save(device);
        return device.toDeviceConfiguration();
    }
}
```

## Secondary Ports (Driven)

Repository implementations are secondary (driven) adapters. The project demonstrates multiple strategies:

- `DeviceNormalizingRepository` — JPA with normalized relational tables
- `DeviceEventSourcingRepository` — Event store (append-only events table)
- `DeviceDocumentSimpleRepository` — JSONB document, no history
- `DeviceDocumentWithHistoryRepository` — JSONB document + event history (`@Primary`)

## Dependency Rules

- **Model** can depend on: shared kernel, `java..`, `lombok..`, `com.fasterxml.jackson..`, `javax.validation..`
- **Services** can depend on: shared kernel, own package, `java..`, `lombok..`, Spring `@Service`/transaction/context
- **Adapters** can depend on: shared kernel, own package, `devices.configuration.tools..`, or classes outside parent package

## Best practices

- Keep port interfaces minimal and domain-oriented
- Never reference adapter types (entities, JPA annotations) in port interfaces
- Services manage transaction boundaries, not adapters

## What to avoid / NOGO

- No adapter types in port method signatures (e.g., `Page<Entity>`)
- No cross-context direct repository calls — use mediator for cross-context flows
- No `@Transactional` in repository adapters (except when event publishing is needed)
