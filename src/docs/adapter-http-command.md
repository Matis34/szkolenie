# HTTP Command Adapter (Write Controllers)

Write-side controllers accept commands via HTTP, delegate to application services, and return state snapshots. They are thin: validation + mapping + service call only.

## Write Controller

```java
@RestController
@RequestMapping("/devices")
public class DeviceController {

    private final DeviceService service;

    public DeviceController(DeviceService service) {
        this.service = service;
    }

    @PatchMapping("/{deviceId}")
    DeviceConfiguration updateDevice(
            @PathVariable String deviceId,
            @RequestBody @Valid UpdateDevice command) {
        return service.updateDevice(command.withDeviceId(deviceId));
    }
}
```

## Command DTO

Commands are immutable records carrying the data needed to execute a business operation.

```java
@Builder
public record UpdateDevice(
    String deviceId,
    Ownership ownership,
    Location location,
    OpeningHours openingHours,
    Settings settings
) {
    public UpdateDevice withDeviceId(String deviceId) {
        return new UpdateDevice(deviceId, ownership, location, openingHours, settings);
    }

    public void apply(Device device) {
        if (ownership != null) device.assignTo(ownership);
        if (location != null) device.updateLocation(location);
        if (openingHours != null) device.updateOpeningHours(openingHours);
        if (settings != null) device.updateSettings(settings);
    }
}
```

**How to implement:**
- Single `@PatchMapping` endpoint per resource with partial update semantics
- Command DTO has `apply(aggregate)` method that delegates to aggregate business methods
- Controller returns snapshot (DTO), never the aggregate
- 404 via `ResponseStatusException(NOT_FOUND)` when resource not found
- `@Valid` for input validation

## Best practices

- Controllers are stateless — all state lives in services and aggregates
- Command DTOs have `with{Field}` helper for setting context (e.g., deviceId from path)
- Apply method checks null to support partial updates

## What to avoid / NOGO

- No business logic in controllers
- No aggregate reference exposed from controller
- No `@Transactional` on controller methods
- No persistence references in controllers
