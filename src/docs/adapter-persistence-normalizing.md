# Normalizing Persistence Adapter

Maps aggregate state to normalized relational tables using JPA. One table per entity, with foreign key relationships.

## Database Schema

```sql
CREATE TABLE device (
    device_id VARCHAR(255) PRIMARY KEY,
    version BIGINT NOT NULL,
    operator VARCHAR(255),
    provider VARCHAR(255),
    street VARCHAR(255),
    house_number VARCHAR(255),
    city VARCHAR(255),
    postal_code VARCHAR(255),
    state VARCHAR(255),
    country VARCHAR(255),
    longitude DECIMAL(18,15),
    latitude DECIMAL(18,15),
    auto_start BOOLEAN,
    remote_control BOOLEAN,
    billing BOOLEAN,
    reimbursement BOOLEAN,
    show_on_map BOOLEAN,
    public_access BOOLEAN
);

CREATE TABLE opening_hours (
    id BIGSERIAL PRIMARY KEY,
    device_id VARCHAR(255) NOT NULL REFERENCES device(device_id),
    day_of_week VARCHAR(20) NOT NULL,
    open24h BOOLEAN,
    closed BOOLEAN,
    open_hour INTEGER,
    close_hour INTEGER
);
```

## Implementation

```java
@Repository
@RequiredArgsConstructor
class DeviceNormalizingRepository implements DeviceRepository {

    private final NormalizedRepository repository;

    @Override
    public Optional<Device> get(String deviceId) {
        return repository.findById(deviceId)
                .map(DeviceEntity::getDevice);
    }

    @Override
    public void save(Device device) {
        DeviceEntity entity = repository.findById(device.deviceId)
                .orElseGet(() -> new DeviceEntity(device.deviceId));
        entity.setDevice(device);
        repository.save(entity);
    }

    @Data
    @Entity
    @Table(name = "device")
    @NoArgsConstructor
    static class DeviceEntity {
        @Id @Column(name = "device_id")
        private String deviceId;
        @Version private Long version;

        private String operator;
        private String provider;
        private String street;
        @Column(name = "house_number")
        private String houseNumber;
        private String city;
        @Column(name = "postal_code")
        private String postalCode;
        @Column(precision = 18, scale = 15)
        private BigDecimal longitude;
        @Column(precision = 18, scale = 15)
        private BigDecimal latitude;

        private boolean autoStart;
        @Column(name = "remote_control")
        private boolean remoteControl;
        @Column(name = "show_on_map")
        private boolean showOnMap;
        @Column(name = "public_access")
        private boolean publicAccess;

        @OneToMany(orphanRemoval = true)
        @JoinColumn(name = "device_id", referencedColumnName = "device_id")
        private List<OpeningHoursEntity> openingHours;

        Device getDevice() {
            return new Device(deviceId, new ArrayList<>(),
                new Ownership(operator, provider), location(), openingHours(), settings());
        }

        void setDevice(Device device) {
            DeviceConfiguration dev = device.toDeviceConfiguration();
            this.operator = dev.ownership().operator();
            this.provider = dev.ownership().provider();
            // ... map remaining columns
        }
    }

    @Data
    @Entity
    @Table(name = "opening_hours")
    @NoArgsConstructor
    static class OpeningHoursEntity {
        @Id @GeneratedValue(strategy = IDENTITY)
        private Long id;
        @Column(name = "device_id")
        private String deviceId;
        private String dayOfWeek;
        private boolean open24h;
        private boolean closed;
        private Integer openHour;
        private Integer closeHour;

        static OpeningHoursEntity of(String deviceId, String dayOfWeek, OpeningTime openingTime) {
            // Convert domain OpeningTime to entity
        }

        OpeningTime toOpeningTime() {
            // Convert entity to domain OpeningTime
        }
    }

    @Repository
    interface NormalizedRepository
        extends CrudRepository<DeviceEntity, String>,
                PagingAndSortingRepository<DeviceEntity, String> { }
}
```

**How to implement:**
- One `@Entity` per table mapping to aggregate fields
- Child entities (e.g., `opening_hours`) with `@OneToMany(orphanRemoval = true)`
- `@Version` for optimistic locking
- Entity-to-domain conversion in `getDevice()` / `setDevice()` methods on the entity itself
- No `@ManyToOne` back-reference to avoid circular dependencies

## Best practices

- Normalized tables enable relational queries
- Entity-to-domain mapping stays inside the entity class (no separate mapper)
- Entity lifecycle (cascade, orphan removal) mirrors aggregate boundaries

## What to avoid / NOGO

- No JPA annotations on domain objects (map in entity only)
- No lazy loading outside the persistence layer
- No bidirectional relationships — keep one direction
- No `@Transactional` in the repository — service layer owns transactions
