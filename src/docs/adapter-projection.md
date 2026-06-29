# Projection Adapter (Read Model Updates)

Projections listen to domain events and update denormalized read models for query efficiency.

## Read Models Entity

```java
@Data
@Accessors(chain = true)
@Entity
@DynamicUpdate
@Table(name = "device_reads")
@NoArgsConstructor
static class DeviceReadsEntity {
    @Id private String deviceId;
    @Version private Long version;
    private String operator;
    private String provider;

    @JdbcTypeCode(SqlTypes.JSON)
    private DevicePin pin;

    @JdbcTypeCode(SqlTypes.JSON)
    private DeviceSummary summary;

    @JdbcTypeCode(SqlTypes.JSON)
    private DeviceConfiguration details;

    @JdbcTypeCode(SqlTypes.JSON)
    private DeviceStatuses statuses;

    @JdbcTypeCode(SqlTypes.JSON)
    private BootNotification boot;

    DeviceReadsEntity setOwnership(Ownership ownership) {
        operator = ownership.operator();
        provider = ownership.provider();
        return this;
    }
}
```

## Projection Implementation

```java
@Component
@Transactional
@AllArgsConstructor
class ReadModelsProjection {

    private final DeviceReadsRepository repository;

    @EventListener
    public void handle(DeviceConfiguration details) {
        DeviceReadsEntity entity = getOrCreate(details.deviceId());
        entity.setOwnership(details.ownership())
            .setDetails(details)
            .setPin(DevicePin.ofNullable(details, entity.getStatuses()))
            .setSummary(DeviceSummary.ofNullable(details, entity.getStatuses()));
        repository.save(entity);
    }

    @EventListener
    public void handle(BootNotification boot) {
        DeviceReadsEntity entity = getOrCreate(boot.deviceId());
        entity.setBoot(boot);
        repository.save(entity);
    }

    @EventListener
    public void handle(DeviceStatuses statuses) {
        DeviceReadsEntity entity = getOrCreate(statuses.deviceId());
        entity.setStatuses(statuses)
            .setPin(DevicePin.ofNullable(entity.getDetails(), statuses))
            .setSummary(DeviceSummary.ofNullable(entity.getDetails(), statuses));
        repository.save(entity);
    }

    private DeviceReadsEntity getOrCreate(String deviceId) {
        return repository.findById(deviceId)
            .orElseGet(() -> new DeviceReadsEntity(deviceId));
    }

    // Query methods
    public Optional<DeviceDetails> findById(String deviceId) {
        return repository.findById(deviceId)
            .map(e -> new DeviceDetails(e.getDetails(), e.getBoot()));
    }

    public List<DevicePin> findAllPins(String provider) {
        return repository.findAllByProvider(provider)
            .map(DeviceReadsEntity::getPin)
            .toList();
    }

    public Page<DeviceSummary> findAllSummary(String provider, Pageable pageable) {
        return repository.findAllByProvider(provider, pageable)
            .map(DeviceReadsEntity::getSummary);
    }
}
```

**How to implement:**
- `@Component` + `@EventListener` methods handle events published by repositories
- Events carry the data needed for the projection
- Read models stored in denormalized `device_reads` table (JSONB columns)
- Projection methods also serve queries — no separate query service layer
- `getOrCreate()` pattern ensures upsert semantics
- `@DynamicUpdate` on entity — only changed columns are updated

## Best practices

- One projection class per read model family
- Event listeners are idempotent — replaying events produces same result
- Update all affected read models in a single listener method
- Projections decouple read-side schema from write-side model

## What to avoid / NOGO

- No business logic in projections — they only transform and persist read models
- No querying the write model from projections
- No blocking/waiting for projections — eventual consistency
- No cascading updates — each projection owns its data
