package devices.configuration.installation;

import jakarta.validation.constraints.NotNull;

record InstallationCommand(
        @NotNull Action action,
        String deviceId,
        GpsCoordinates coordinates
) {
    enum Action {
        SELF_ASSIGN,
        ASSIGN_DEVICE,
        CAPTURE_GPS
    }
}
