package devices.configuration.installation;

import java.time.Instant;

record InstallationSummary(
        String workOrderId,
        InstallationStatus status,
        String installerName,
        Instant createdAt
) {
}
