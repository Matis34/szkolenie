package devices.configuration.installation;

import java.time.Instant;

record BootStatusResponse(
        String workOrderId,
        BootNotification bootNotification,
        Instant receivedAt,
        Confirmation confirmation
) {
    static BootStatusResponse from(InstallationDetails d) {
        if (d.bootNotification() == null) {
            return new BootStatusResponse(d.workOrderId(), null, null, null);
        }
        return new BootStatusResponse(
                d.workOrderId(),
                d.bootNotification(),
                null,
                d.bootConfirmed() ? new Confirmation(true, null, null) : null
        );
    }

    record Confirmation(boolean confirmed, Instant confirmedAt, String confirmedBy) {}
}
