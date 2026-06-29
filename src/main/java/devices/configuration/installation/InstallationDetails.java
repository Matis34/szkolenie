package devices.configuration.installation;

import java.time.Instant;

public record InstallationDetails(
        String workOrderId,
        InstallationStatus status,
        Installer installer,
        String deviceId,
        BootNotification bootNotification,
        boolean bootConfirmed,
        GpsCoordinates gpsCoordinates,
        boolean satFormCompleted,
        Instant createdAt,
        Instant assignedAt,
        Instant completedAt) {
}
