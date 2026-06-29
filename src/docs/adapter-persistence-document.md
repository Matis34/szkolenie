# Document Persistence Adapter

Stores the aggregate state as a JSONB document (snapshot). Two variants: simple (snapshot only) and with history (snapshot + event log).

## Database Schema

```sql
CREATE TABLE device_document (
    device_id VARCHAR(255) PRIMARY KEY,
    version BIGINT NOT NULL,
    device JSONB NOT NULL
);
```

## Implementation (With History — Default)

```java
@Primary
@Repository
@AllArgsConstructor
class DeviceDocumentWithHistoryRepository implements DeviceRepository {

    private final DocumentRepository documents;
    private final EventRepository events;
    private final ApplicationEventPublisher publisher;

    @Override
    public Optional<Device> get(String deviceId) {
        return documents.findById(deviceId)
                .map(DeviceDocumentEntity::getDevice);
    }

    @Override
    public void save(Device device) {
        List<DomainEvent> emitted = eventsEmittedFrom(device);

        // Save JSONB document snapshot
        documents.save(documents.findById(device.deviceId)
                .orElseGet(() -> new DeviceDocumentEntity(device.deviceId))
                .setDevice(device));

        // Save event history
        emitted.forEach(event ->
            events.save(new DeviceEventEntity(device.deviceId, event)));

        // Publish events and state change notification
        if (!emitted.isEmpty()) {
            publisher.publishEvent(device.toDeviceConfiguration());
        }
        emitted.forEach(publisher::publishEvent);
    }

    private static List<DomainEvent> eventsEmittedFrom(Device device) {
        List<DomainEvent> emitted = List.copyOf(device.events);
        device.events.clear();
        return emitted;
    }

    @Entity
    @Table(name = "device_document")
    @NoArgsConstructor
    static class DeviceDocumentEntity {
        @Id private String deviceId;
        @Version private long version;
        @Getter @JdbcTypeCode(SqlTypes.JSON)
        private Device device;

        DeviceDocumentEntity setDevice(Device device) {
            this.device = device;
            return this;
        }
        DeviceDocumentEntity(String deviceId) { this.deviceId = deviceId; }
    }

    @Repository
    interface DocumentRepository
        extends CrudRepository<DeviceDocumentEntity, String>,
                PagingAndSortingRepository<DeviceDocumentEntity, String> { }

    @Entity
    @Table(name = "device_events")
    @NoArgsConstructor
    static class DeviceEventEntity {
        @Id private UUID id;
        private String deviceId;
        private String type;
        private Instant time;
        @JdbcTypeCode(SqlTypes.JSON)
        private DomainEvent event;

        DeviceEventEntity(String deviceId, DomainEvent event) {
            this.id = UUID.randomUUID();
            this.deviceId = deviceId;
            this.type = EventTypes.of(event).type();
            this.time = Instant.now();
            this.event = event;
        }
    }

    @Repository
    interface EventRepository extends CrudRepository<DeviceEventEntity, UUID> { }
}
```

## Implementation (Simple — No History)

```java
@Repository
@AllArgsConstructor
class DeviceDocumentSimpleRepository implements DeviceRepository {

    private final DocumentRepository documents;

    @Override
    public Optional<Device> get(String deviceId) {
        return documents.findById(deviceId)
                .map(DeviceDocumentEntity::getDevice);
    }

    @Override
    public void save(Device device) {
        documents.save(documents.findById(device.deviceId)
                .orElseGet(() -> new DeviceDocumentEntity(device.deviceId))
                .setDevice(device));
    }

    @Entity
    @Table(name = "device_document")
    @NoArgsConstructor
    static class DeviceDocumentEntity {
        @Id private String deviceId;
        @Version private long version;
        @Getter @JdbcTypeCode(SqlTypes.JSON)
        private Device device;

        DeviceDocumentEntity setDevice(Device device) {
            this.device = device;
            return this;
        }
        DeviceDocumentEntity(String deviceId) { this.deviceId = deviceId; }
    }

    @Repository
    interface DocumentRepository
        extends CrudRepository<DeviceDocumentEntity, String>,
                PagingAndSortingRepository<DeviceDocumentEntity, String> { }
}
```

**How to implement:**
- JSONB column stores the full `Device` aggregate directly
- `@Version` for optimistic locking on the document entity
- With-history variant also persists events for audit trail
- Snapshot enables fast reads — no event replay needed

## Best practices

- `@Primary` marks the default repository implementation
- Optimistic locking prevents concurrent write conflicts
- JSONB allows schema flexibility without migrations
- Snapshot is the source of truth; events are optional audit trail

## What to avoid / NOGO

- No business logic in the entity or repository
- No cross-references between documents
- No manual version management — use `@Version`
