# Event Sourcing Persistence Adapter

Stores domain events in an append-only `device_events` table. The aggregate is reconstructed by replaying the latest event of each type.

## Database Schema

```sql
CREATE TABLE device_events (
    id UUID PRIMARY KEY,
    device_id VARCHAR(255) NOT NULL,
    type VARCHAR(255) NOT NULL,
    time TIMESTAMP NOT NULL,
    event JSONB NOT NULL
);
```

## Implementation

```java
@Repository
@AllArgsConstructor
class DeviceEventSourcingRepository implements DeviceRepository {

    private final EventRepository repository;
    private final ApplicationEventPublisher publisher;

    @Override
    public Optional<Device> get(String deviceId) {
        List<DomainEvent> history = repository.findByDeviceId(deviceId).stream()
                .map(DeviceEventEntity::getEvent)
                .map(LegacyDomainEvent::normalise)
                .collect(Collectors.toList());
        if (history.isEmpty()) return Optional.empty();

        Collections.reverse(history);
        LastEvents events = LastEvents.fromHistoryOf(history);
        Device device = new Device(deviceId, new ArrayList<>(),
                events.getOrNull(OwnershipUpdated.class, OwnershipUpdated::ownership),
                events.getOrNull(LocationUpdated.class, LocationUpdated::location),
                events.getOrDefault(OpeningHoursUpdated.class,
                    OpeningHoursUpdated::openingHours, OpeningHours.alwaysOpened()),
                events.getOrDefault(SettingsUpdated.class,
                    SettingsUpdated::settings, Settings.defaultSettings())
        );
        return Optional.of(device);
    }

    @Override
    public void save(Device device) {
        List<DomainEvent> events = emittedFrom(device);
        events.forEach(event -> {
            repository.save(new DeviceEventEntity(
                device.deviceId, EventTypes.of(event), event));
            publisher.publishEvent(event);
        });
        if (!events.isEmpty()) {
            publisher.publishEvent(device.toDeviceConfiguration());
        }
    }

    private static List<DomainEvent> emittedFrom(Device device) {
        List<DomainEvent> emitted = List.copyOf(device.events);
        device.events.clear();
        return emitted;
    }

    @Entity
    @Table(name = "device_events")
    @NoArgsConstructor
    static class DeviceEventEntity {
        @Id private UUID id;
        private String deviceId;
        private String type;
        private Instant time;
        @Getter @JdbcTypeCode(SqlTypes.JSON)
        private DomainEvent event;

        DeviceEventEntity(String deviceId, EventTypes.Type type, DomainEvent event) {
            this.id = UUID.randomUUID();
            this.deviceId = deviceId;
            this.type = type.type();
            this.time = Instant.now();
            this.event = event;
        }
    }

    @Repository
    interface EventRepository extends CrudRepository<DeviceEventEntity, UUID> {
        @Query(value = """
            select distinct on (type) *
            from device_events
            where device_id = :deviceId
            order by type, time desc""", nativeQuery = true)
        List<DeviceEventEntity> findByDeviceId(String deviceId);
    }
}
```

**How to implement:**
- Append-only event table with JSONB event payload
- Save drains events from the aggregate, persists them, then publishes them
- Get loads the latest event of each type, deserializes, and calls `LastEvents.fromHistoryOf()` to reconstruct aggregate
- `@JsonTypeInfo` + `@JsonSubTypes` for polymorphic deserialization of events
- Legacy events go through `LegacyDomainEvent.normalise()` for forward migration

## Best practices

- Events are the source of truth; the aggregate is a derived state
- `distinct on (type)` query gets the latest event per type efficiently
- Event type string enables schema versioning (`OwnershipUpdated_v2`)
- Events published via `ApplicationEventPublisher` for projections

## What to avoid / NOGO

- No updating or deleting events (append-only)
- No business logic in the repository
- No querying events table for read models — use projections
