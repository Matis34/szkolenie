# ArchUnit Architecture Rules

ArchUnit enforces the project's architectural constraints automatically. Every bounded context has its own architecture test.

## Shared Rules (ArchitectureDescription)

```java
public class ArchitectureDescription {

    static final String ROOT_PACKAGE = "devices.configuration..";

    static final DescribedPredicate<JavaClass> areModels =
        and(resideInAPackage(ROOT_PACKAGE), not(isService()), not(isAdapter()));

    static final DescribedPredicate<JavaClass> areServices =
        simpleNameEndingWith("Service");

    static final DescribedPredicate<JavaClass> areAdapters =
        simpleNameEndingWith("Controller")
            .or(simpleNameEndingWith("Repository"))
            .or(simpleNameEndingWith("Projection"))
            .or(simpleNameEndingWith("Entity"));

    static final DescribedPredicate<JavaClass> areMediators =
        resideInAPackage("..mediators..");
}
```

## Layer Dependency Rules

- **Model** → can depend on: model, shared kernel, `java..`, `lombok..`, `com.fasterxml.jackson..`, `javax.validation..`
- **Services** → can depend on: shared kernel, own package, `java..`, `lombok..`, Spring `@Service`, `@Transactional`, context
- **Adapters** → can depend on: shared kernel, own package, `devices.configuration.tools..`, or outside parent package

## Context Isolation Example

```java
@AnalyzeClasses(packages = "devices.configuration")
class ArchitectureOfDeviceContextTest {

    @ArchTest
    static final ArchRule model_should_only_be_accessed_from_within_its_package =
        classes().that().are(areModels)
            .and().resideInAPackage("..device..")
            .should().onlyBeAccessed()
            .byAnyPackage("..device..", "..tools..", "..mediators..");
}
```

## How to implement

- Create `ArchitectureOf{Context}Test` for each new bounded context
- Define context-specific shared kernel exports using `belongToAnyOf(ExportedClass.class)`
- Add import rules for cross-context dependencies
- Keep rules in `ArchitectureDescription` for reuse

```java
@AnalyzeClasses(packages = "devices.configuration")
class ArchitectureOfCommunicationContextTest {

    private static final DescribedPredicate<JavaClass> communicationExports =
        belongToAnyOf(BootNotification.class, DeviceStatuses.class, KnownDevices.class);

    @ArchTest
    static final ArchRule communication_should_only_import_device_exports =
        classes().that().resideInAPackage("..communication..")
            .should().onlyDependOnAnyPackage(
                "..communication..", "..tools..", "..device..",
                "java..", "lombok..", "org.springframework.."
            );
}
```

## Best practices

- Architecture tests run in every build — no skipping
- New context = new architecture test class (e.g., `ArchitectureOfInstallationContextTest`)
- Exports lists must be kept in sync with actual shared types
- Tests must pass before adding new shared kernel exports

## What to avoid / NOGO

- No weakening rules to make cross-context code compile
- No `@Ignore` on architecture tests
- No adding exports without updating the architecture test
- No using `onionArchitecture()` from ArchUnit — custom predicates match project conventions
