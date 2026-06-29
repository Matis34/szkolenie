# Code Structure

The project is a **modular monolith** organized into bounded contexts under `devices.configuration.{context}`. Each context is fully isolated with its own model, services, and adapters, enforced by ArchUnit tests.

## Package Layout

```
devices.configuration/
  {context}/
    {Aggregate}.java           # Aggregate root (package-private)
    {ValueObject}.java         # Immutable value objects (records)
    DomainEvent.java           # Domain events (sealed interface or records)
    {Feature}Service.java      # Application service
    {Feature}Controller.java   # REST controller (write adapters)
    {Feature}ReadsController.java  # REST controller (read adapters)
    {Feature}Repository.java   # Repository port (interface)
    {Strategy}{Feature}Repository.java  # Persistence adapter implementation
    {Feature}Projection.java   # Event listener / projector
```

## Contexts

| Context | Package | Purpose |
|---|---|---|---|
| **Device** | `device` | Core domain: device configuration CRUD, business rules |
| **Communication** | `communication` | Protocol handling (IoT16/IoT20 boot notification) |
| **Installation** | `installation` | Installation process: work order lifecycle, installer/device assignment, boot confirmation, GPS capture, finalization |
| **Search** | `search` | CQRS read-side projections and queries |
| **Shared Kernel** | `tools` | Cross-cutting utilities (JSON, features, events) |

## Naming Conventions

| Element | Convention | Example |
|---|---|---|
| Aggregate | No suffix, clean name | `Device` |
| Value Object | Record, business name | `Ownership`, `Location` |
| Domain Event | `{Noun}{PastParticiple}` | `OwnershipUpdated` |
| Service | `{Context}Service` | `DeviceService` |
| Controller | `{Feature}Controller` | `DeviceController` |
| Repository port | `{Aggregate}Repository` (interface) | `DeviceRepository` |
| Repository adapter | `{Strategy}{Aggregate}Repository` | `DeviceEventSourcingRepository` |
| Projection | `{View}Projection` | `ReadModelsProjection` |
| Read Model | `Device{ViewName}` | `DeviceSummary`, `DevicePin` |
| Command DTO | `{Verb}{Noun}` | `UpdateDevice` |
| Fixture | `{Context}Fixture` | `DeviceFixture` |
| Architecture test | `ArchitectureOf{Context}Test` | `ArchitectureOfDeviceContextTest` |

## How to implement

- Create a new package under `devices.configuration.{context}` for each bounded context
- Keep aggregate root package-private — never export it outside its package
- Place repository interfaces in the context package (ports), implementations in same file as inner classes
- Follow naming conventions exactly — ArchUnit tests enforce them
- Register new contexts in architecture tests

## Best practices

- Each context owns its persistence, its model, and its public API surface
- Shared kernel (`tools`) is the only cross-cutting package — minimize additions
- Services coordinate aggregate lifecycle; adapters handle I/O

## What to avoid / NOGO

- No cross-context imports of internal model classes
- No package-private aggregate used outside its context
- No bypassing the service layer from controllers
