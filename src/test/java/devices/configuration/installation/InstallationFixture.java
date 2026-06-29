package devices.configuration.installation;

import java.util.UUID;

public class InstallationFixture {

    public static String randomId() {
        return "WO-" + UUID.randomUUID().toString().substring(0, 8);
    }

    public static InstallationProcess givenPendingInstallation() {
        return InstallationProcess.newInstallation(randomId());
    }

    public static InstallationProcess givenAssignedInstallation() {
        InstallationProcess process = givenPendingInstallation();
        process.selfAssign(installer());
        return process;
    }

    public static InstallationProcess givenInProgressInstallation() {
        InstallationProcess process = givenAssignedInstallation();
        process.assignDevice(deviceId());
        return process;
    }

    public static InstallationProcess givenCompletedInstallation() {
        InstallationProcess process = givenInProgressInstallation();
        process.receiveBootNotification(bootNotification());
        process.captureGps(gpsCoordinates());
        process.markSatFormAsCompleted();
        process.complete();
        return process;
    }

    public static Installer installer() {
        return new Installer("user-123", "Jan Kowalski");
    }

    public static Installer otherInstaller() {
        return new Installer("user-456", "Anna Nowak");
    }

    public static String deviceId() {
        return "ALF-98262561";
    }

    public static String otherDeviceId() {
        return "EVB-P4562137";
    }

    public static BootNotification bootNotification() {
        return new BootNotification(
                deviceId(),
                BootNotification.Protocols.IoT16,
                "Alfen BV",
                "NG920-52506",
                "SN-001",
                "v1.0"
        );
    }

    public static BootNotification bootNotificationForDevice(String deviceId) {
        return new BootNotification(
                deviceId,
                BootNotification.Protocols.IoT16,
                "Alfen BV",
                "NG920-52506",
                "SN-001",
                "v1.0"
        );
    }

    public static GpsCoordinates gpsCoordinates() {
        return new GpsCoordinates(51.09836221719513, 16.931752852309156);
    }

    public static GpsCoordinates otherGpsCoordinates() {
        return new GpsCoordinates(51.11745363251369, 16.997318413019084);
    }
}
