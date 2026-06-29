# Bounded Contexts

The project is organized as a **modular monolith** with strict bounded context isolation. Each context has its own model, services, persistence, and public API.

## Context Map

| Context | Package | Responsibility | Exports | Imports |
|---|---|---|---|---|---|
| **Device** | `device` | Device configuration CRUD, business rules | `UpdateDevice`, `DeviceConfiguration`, `Ownership`, `Location` | — |
| **Communication** | `communication` | Protocol handling (IoT16/IoT20 boot notification) | `BootNotification`, `DeviceStatuses`, `KnownDevices` | `DeviceConfiguration`, `Ownership` |
| **Installation** | `installation` | Installation process lifecycle: work order, installer/device assignment, boot confirmation, GPS capture, finalization | `InstallationDetails`, `Installer`, `GpsCoordinates`, `BootNotification`, `InstallationService` | — |
| **Search** | `search` | CQRS read-side, projections | — | `BootNotification`, `DeviceStatuses`, `DeviceConfiguration`, `Location`, `Ownership`, `InstallationDetails` |
| **Shared Kernel** | `tools` | Cross-cutting utilities | `JsonConfiguration`, `FeatureConfiguration`, `EventTypes` | — |

## Shared Kernel

The `tools` package contains utilities shared across all contexts. Additions to shared kernel require explicit architecture test updates.

Exports from each context are explicitly listed in ArchUnit tests:

```java
private static final DescribedPredicate<JavaClass> deviceExports =
    belongToAnyOf(UpdateDevice.class, DeviceConfiguration.class,
                  Ownership.class, Location.class);
```

## Dependency Policy

- Contexts communicate through events (`ApplicationEventPublisher`)
- Cross-context service calls go through **mediators** (see `adapter-mediator.md`)
- Shared kernel types are the only cross-context shared classes
- ArchUnit enforces: no cross-context imports of internal model classes

## Best practices

- Each context owns its database tables — no table sharing
- Each context has its own Architecture test (`ArchitectureOf{Context}Test`)
- Shared kernel is minimized — prefer event-based communication
- New contexts must register their exports/imports in architecture tests

## What to avoid / NOGO

- No cross-context imports of internal classes (only exported types)
- No direct service-to-service calls between contexts (use mediator)
- No shared entities or database tables between contexts
- No weakening ArchUnit rules to make cross-context code compile
