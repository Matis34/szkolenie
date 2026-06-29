# Policy / Business Decision

Business decisions and derived state are encapsulated in policy objects and computed value objects. These contain no side effects — they only compute and return results.

## Derived State via Value Objects

Business rules that produce derived/computed state are implemented as private methods on the aggregate, exposed through snapshot objects.

```java
// Inside Device aggregate
private Violations checkViolations() {
    return Violations.builder()
        .operatorNotAssigned(ownership.operator() == null)
        .providerNotAssigned(ownership.provider() == null)
        .locationMissing(location == null)
        .showOnMapButMissingLocation(settings.isShowOnMap() && location == null)
        .showOnMapButNoPublicAccess(settings.isShowOnMap() && !settings.isPublicAccess())
        .build();
}

// Policy applied in snapshot creation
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
```

Visibility is a derived value object based on violations and settings:

```java
public record Visibility(boolean visible, boolean showOnMap) {
    public static Visibility basedOn(boolean isValidAndPublic, boolean showOnMap) {
        return new Visibility(isValidAndPublic, showOnMap);
    }
}
```

**How to implement:**
- Business decisions return value objects, not void
- Policy methods are stateless — take input, return output
- Use `@Builder` for complex result types with many fields
- Composite decisions call multiple private methods and aggregate results

## Feature Configuration (Toggle)

Generic JSON-based feature flag service for configurable business decisions.

```java
@Service
@Transactional
public class FeatureConfiguration {

    private final ConfigurationRepository repository;

    public <T> Optional<T> get(String name, Class<T> type) {
        return repository.findByName(name)
            .map(e -> e.configuration)
            .map(json -> deserialize(json, type));
    }

    public Configuration save(String name, Object configuration) {
        JsonNode json = JsonConfiguration.OBJECT_MAPPER.valueToTree(configuration);
        ConfigurationEntity entity = repository.findByName(name)
            .orElseGet(() -> new ConfigurationEntity(name));
        entity.configuration = json;
        repository.save(entity);
        return new Configuration(name, json);
    }
}
```

**How to implement:**
- Feature toggles stored as JSONB in `features_configuration` table
- Type-safe deserialization via Jackson
- No static feature flags — all configs are runtime-changeable

## Best practices

- Policy objects are pure functions — no dependencies on services or repositories
- Derived state is computed from aggregate state, not stored redundantly
- Feature toggles are read at decision time, not cached indefinitely

## What to avoid / NOGO

- No business decisions in controllers, projections, or mediators
- No stored boolean columns that can be derived from other data
- No `if/else` chains for business rules — extract into named policy methods
