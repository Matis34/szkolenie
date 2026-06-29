package devices.configuration.installation;

import java.time.Instant;

record InstallationResponse(
        String workOrderId,
        InstallationStatus status,
        InstallerResponse installer,
        DeviceResponse device,
        LocationResponse location,
        String satFormStatus,
        Timestamps timestamps
) {
    static InstallationResponse from(InstallationDetails d) {
        return new InstallationResponse(
                d.workOrderId(),
                d.status(),
                d.installer() != null
                        ? new InstallerResponse(d.installer().installerId(), d.installer().name())
                        : null,
                d.deviceId() != null
                        ? new DeviceResponse(d.deviceId(), "ASSIGNED")
                        : null,
                d.gpsCoordinates() != null
                        ? new LocationResponse(d.gpsCoordinates().latitude(), d.gpsCoordinates().longitude())
                        : null,
                d.satFormCompleted() ? "COMPLETED" : "PENDING",
                new Timestamps(d.createdAt(), d.assignedAt(), null, d.completedAt())
        );
    }

    record InstallerResponse(String id, String name) {}

    record DeviceResponse(String id, String status) {}

    record LocationResponse(double latitude, double longitude) {}

    record Timestamps(Instant createdAt, Instant assignedAt, Instant startedAt, Instant completedAt) {}
}
