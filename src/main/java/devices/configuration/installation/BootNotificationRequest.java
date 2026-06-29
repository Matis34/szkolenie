package devices.configuration.installation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record BootNotificationRequest(
        @NotBlank String deviceId,
        @NotNull BootNotification.Protocols protocol,
        @NotBlank String vendor,
        @NotBlank String model,
        @NotBlank String serial,
        @NotBlank String firmware
) {
    BootNotification toDomain() {
        return new BootNotification(deviceId, protocol, vendor, model, serial, firmware);
    }
}
