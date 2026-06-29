package devices.configuration.installation;

import java.time.Instant;

record FinalizeResponse(
        String workOrderId,
        InstallationStatus status,
        Timestamps timestamps
) {
    static FinalizeResponse from(InstallationDetails d) {
        return new FinalizeResponse(
                d.workOrderId(),
                d.status(),
                new Timestamps(d.completedAt())
        );
    }

    record Timestamps(Instant completedAt) {}
}
