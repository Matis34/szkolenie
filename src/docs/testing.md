# Testing

Follow the test pyramid: unit tests (fast, no Spring context), integration tests (Testcontainers), architecture tests (ArchUnit).

## Test Pyramid

| Level | Technology | What to test | Examples |
|---|---|---|---|
| **Unit** | JUnit 5 | Aggregates, Value Objects, Services (with fake repos) | `DeviceTest`, `VisibilityTest`, `DeviceServiceTest`, `InstallationProcessTest` |
| **Architecture** | ArchUnit | Package dependencies, layer isolation, naming conventions | `ArchitectureOfDeviceContextTest` |
| **Integration** | Testcontainers PostgreSQL + Keycloak | Persistence adapters, projections | `DeviceNormalizingRepositoryTest`, `ReadModelsProjectionTest` |
| **Contract** | Pact (consumer/provider) | API compatibility | Dependencies present |

## Unit Testing Aggregate

```java
class DeviceTest {

    @Test
    void shouldAssignOwnership() {
        Device device = Device.newDevice("dev-1");
        Ownership ownership = Ownership.of("ACME Corp", "provider");

        device.assignTo(ownership);

        DeviceConfiguration config = device.toDeviceConfiguration();
        assertThat(config.ownership()).isEqualTo(ownership);
    }

    @Test
    void shouldRejectDuplicateAssignment() {
        Device device = Device.newDevice("dev-1");
        Ownership ownership = Ownership.of("ACME Corp", "provider");
        device.assignTo(ownership);

        device.assignTo(ownership);

        assertThat(device.events).hasSize(1); // idempotent — no duplicate event
    }
}
```

## Unit Testing Service (with Fake Repository)

```java
class DeviceServiceTest {

    private final FakeRepository repository = new FakeRepository();
    private final DeviceService service = new DeviceService(repository);

    @Test
    void shouldCreateNewDevice() {
        DeviceConfiguration config = service.createNewDevice("dev-1");
        assertThat(config.deviceId()).isEqualTo("dev-1");
        assertThat(repository.savedDevice.deviceId).isEqualTo("dev-1");
    }

    private static class FakeRepository implements DeviceRepository {
        Device savedDevice;

        @Override
        public Optional<Device> get(String deviceId) {
            return Optional.empty();
        }

        @Override
        public void save(Device device) {
            savedDevice = device;
        }
    }
}
```

## Integration Testing (with Testcontainers)

```java
@IntegrationTest
class DeviceDocumentWithHistoryRepositoryTest {

    @Autowired
    private DeviceDocumentWithHistoryRepository repository;

    @Autowired
    private ApplicationEvents events;

    @Test
    void shouldSaveAndLoadDevice() {
        Device device = DeviceFixture.givenDevice("dev-1");

        repository.save(device);

        Device loaded = repository.get("dev-1").orElseThrow();
        assertThat(loaded.toDeviceConfiguration().deviceId())
            .isEqualTo("dev-1");
    }

    @Test
    void shouldEmitEventsOnSave() {
        Device device = DeviceFixture.givenDevice("dev-2");

        repository.save(device);

        assertThat(events.stream(OwnershipUpdated.class)).hasSize(1);
    }
}
```

## Custom Test Assertions

```java
class DeviceConfigurationAssert
        extends AbstractAssert<DeviceConfigurationAssert, DeviceConfiguration> {

    public static DeviceConfigurationAssert assertThat(DeviceConfiguration actual) {
        return new DeviceConfigurationAssert(actual);
    }

    public DeviceConfigurationAssert hasNoViolations() {
        isNotNull();
        if (!actual.violations().isValid()) {
            failWithMessage("Expected no violations but got %s", actual.violations());
        }
        return this;
    }
}
```

## Test Fixtures (Object Mother)

```java
public class DeviceFixture {

    public static Device givenDevice(String deviceId) {
        Device device = Device.newDevice(deviceId);
        device.assignTo(Ownership.of("TestOperator", "TestProvider"));
        device.updateLocation(new Location(
            "Street", "1", "City", "00-000", null, "PL",
            new Location.Coordinates(52.0, 21.0)));
        device.updateOpeningHours(OpeningHours.alwaysOpened());
        return device;
    }
}
```

For stateful aggregates with state machines, provide fixtures for each state:

```java
public class InstallationFixture {

    public static InstallationProcess givenPendingInstallation() {
        return InstallationProcess.newInstallation(randomId());
    }

    public static InstallationProcess givenAssignedInstallation() {
        InstallationProcess process = givenPendingInstallation();
        process.selfAssign(installer());
        return process;
    }

    public static InstallationProcess givenInProgressInstallation() {
        InstallationProcess process = givenAssignedInstallation();
        process.assignDevice(deviceId());
        return process;
    }

    public static InstallationProcess givenCompletedInstallation() {
        InstallationProcess process = givenInProgressInstallation();
        process.receiveBootNotification(bootNotification());
        process.captureGps(gpsCoordinates());
        process.markSatFormAsCompleted();
        process.finalize();
        return process;
    }
}
```

## How to implement

- Unit tests: create aggregate with static factory, exercise command methods, assert on snapshot
- Service tests: use `FakeRepository` (in-memory), no Mockito mocks for repository
- Integration tests: annotate with `@IntegrationTest` (Testcontainers auto-start), test save/load round-trips
- Architecture tests: extend `ArchitectureDescription` rules for new contexts

## Best practices

- One `Fixture` class per context for test data creation
- Custom `Assert` class per main read model for readable assertions
- Integration tests cover each persistence adapter independently
- Architecture tests run in every build — don't skip them

## What to avoid / NOGO

- No testing domain logic only through integration tests
- No mutable shared fixture instances across tests
- No skipping architecture tests for new contexts
- No Mockito for repository — use fake implementations
