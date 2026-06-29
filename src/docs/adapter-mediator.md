# Mediator / Cross-Context Orchestration

When a use case spans multiple bounded contexts, a **mediator** orchestrates the flow. Mediators live in `..mediators..` packages and may call services from different contexts.

## Rules

- Mediators are the **only** components allowed to call services from multiple contexts
- Mediators never contain business logic — they only orchestrate service calls
- Each context's internal model remains package-private; mediators work through public service APIs

## How to implement

```java
package devices.configuration.mediators;

@Component
public class DeviceBootNotificationMediator {

    private final DeviceService deviceService;
    private final CommunicationService communicationService;

    public DeviceBootNotificationMediator(
            DeviceService deviceService,
            CommunicationService communicationService) {
        this.deviceService = deviceService;
        this.communicationService = communicationService;
    }

    @Transactional
    public void handleBootNotification(String deviceId, BootNotification notification) {
        DeviceConfiguration device = deviceService.getDevice(deviceId);
        CommunicationService.BootResponse response =
            communicationService.processBoot(deviceId, notification);
        // orchestrate: update device status, create notification, etc.
    }
}
```

**How to implement:**
- Place mediator in `devices.configuration.mediators` package
- Mediator depends on service interfaces (not repositories or models) from each context
- Each orchestration step delegates to the appropriate service
- `@Transactional` at the mediator level for cross-context consistency

## Best practices

- Mediators are the only cross-context dependency point — keeps contexts independent
- Mediator methods correspond to use cases, not CRUD operations
- Keep mediators stateless; all state lives in services and aggregates

## What to avoid / NOGO

- No business logic or domain decisions in mediators
- No direct repository access from mediators — always go through services
- No cross-context imports of internal model classes
- No bypassing the mediator — contexts don't call each other's services directly
