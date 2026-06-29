package devices.configuration.installation;

import java.time.Instant;

record BootNotificationResponse(
        String workOrderId,
        InstallationStatus status,
        BootNotification bootNotification,
        Instant receivedAt,
        Confirmation confirmation
) {
    static BootNotificationResponse confirmed(String workOrderId, InstallationStatus status,
                                                BootNotification bootNotification, String confirmedBy) {
        var now = Instant.now();
        return new BootNotificationResponse(
                workOrderId, status, bootNotification, now,
                new Confirmation(true, now, confirmedBy)
        );
    }

    static BootNotificationResponse unconfirmed(String workOrderId, InstallationStatus status,
                                                  BootNotification bootNotification) {
        return new BootNotificationResponse(
                workOrderId, status, bootNotification, Instant.now(), null
        );
    }

    record Confirmation(boolean confirmed, Instant confirmedAt, String confirmedBy) {}
}
