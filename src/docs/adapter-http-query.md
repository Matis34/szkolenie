# HTTP Query Adapter (Read Controllers)

Read-side controllers expose data through content-negotiated representations. They query projections/read models, never the write model.

## Read Controller

```java
@RestController
@RequestMapping("/devices")
public class DeviceReadsController {

    private final ReadModelsProjection projection;

    public DeviceReadsController(ReadModelsProjection projection) {
        this.projection = projection;
    }

    @GetMapping(produces = "application/vnd.device.summary+json")
    Page<DeviceSummary> getSummaries(
            @RequestParam("provider") String provider,
            Pageable pageable) {
        return projection.findAllSummary(provider, pageable);
    }

    @GetMapping(produces = "application/vnd.device.pin+json")
    List<DevicePin> getPins(@RequestParam("provider") String provider) {
        return projection.findAllPins(provider);
    }

    @GetMapping("/{deviceId}")
    Optional<DeviceDetails> getDetails(@PathVariable String deviceId) {
        return projection.findById(deviceId);
    }
}
```

**How to implement:**
- One controller per resource, separate from write controller
- Content negotiation via `produces` with custom media types
- Return `Page<T>` with Spring Data `Pageable` for paginated endpoints
- Return `Optional<T>` or `List<T>` for non-paginated endpoints
- Queries go through projections, never through the repository

## Best practices

- Read models are denormalized for the specific view (summary vs details vs pin)
- Custom media types enable versioning of representations
- Controllers are thin — no business logic, no domain model references

## What to avoid / NOGO

- No querying the write model (aggregate repository) for read APIs
- No domain model types exposed in read controller responses
- No `@Transactional` on read endpoints
