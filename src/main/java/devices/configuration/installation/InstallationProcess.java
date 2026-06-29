package devices.configuration.installation;

import lombok.AllArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static devices.configuration.installation.DomainEvent.*;
import static devices.configuration.installation.InstallationStatus.*;
import static java.util.Objects.requireNonNull;

@AllArgsConstructor
class InstallationProcess {
    final String workOrderId;
    final List<DomainEvent> events;
    private InstallationStatus status;
    private Installer installer;
    String deviceId;
    private BootNotification bootNotification;
    private boolean bootConfirmed;
    private GpsCoordinates gpsCoordinates;
    private boolean satFormCompleted;
    private Instant createdAt;
    private Instant assignedAt;
    private Instant completedAt;

    static InstallationProcess newInstallation(String workOrderId) {
        requireNonNull(workOrderId);
        var process = new InstallationProcess(
                workOrderId,
                new ArrayList<>(),
                PENDING,
                null, null, null, false,
                null, false,
                Instant.now(), null, null
        );
        process.events.add(new InstallationCreated(workOrderId));
        return process;
    }

    void selfAssign(Installer installer) {
        requireNonNull(installer);
        ensureCanAssign("Cannot assign installer to completed installation");
        if (Objects.equals(this.installer, installer)) return;
        ensure(this.status == PENDING, "Can only self-assign to PENDING work orders");
        this.installer = installer;
        this.status = ASSIGNED;
        this.assignedAt = Instant.now();
        events.add(new InstallerAssigned(workOrderId, installer));
    }

    void reassignInstaller(Installer installer) {
        requireNonNull(installer);
        ensureNotCompleted("Cannot reassign installer on completed installation");
        if (!Objects.equals(this.installer, installer)) {
            this.installer = installer;
            if (this.status == PENDING) {
                this.status = ASSIGNED;
            }
            this.assignedAt = Instant.now();
            events.add(new InstallerAssigned(workOrderId, installer));
        }
    }

    void assignDevice(String deviceId) {
        requireNonNull(deviceId);
        ensureNotCompleted("Cannot assign device to completed installation");
        ensureInstallerAssigned("Must assign installer before assigning device");
        if (!Objects.equals(this.deviceId, deviceId)) {
            this.deviceId = deviceId;
            this.bootNotification = null;
            this.bootConfirmed = false;
            if (this.status == ASSIGNED) {
                this.status = IN_PROGRESS;
            }
            events.add(new DeviceAssigned(workOrderId, deviceId));
        }
    }

    void receiveBootNotification(BootNotification notification) {
        requireNonNull(notification);
        ensureNotCompleted("Cannot receive boot notification on completed installation");
        ensureDeviceAssigned("No device assigned to receive boot notification");
        this.bootNotification = notification;
        events.add(new BootNotificationReceived(workOrderId, notification));
        if (deviceId.equals(notification.deviceId())) {
            this.bootConfirmed = true;
            this.status = DEVICE_CONFIRMED;
            events.add(new BootConfirmed(workOrderId, deviceId));
        }
    }

    void captureGps(GpsCoordinates coordinates) {
        requireNonNull(coordinates);
        ensureNotCompleted("Cannot capture GPS on completed installation");
        if (!Objects.equals(this.gpsCoordinates, coordinates)) {
            this.gpsCoordinates = coordinates;
            events.add(new GpsCaptured(workOrderId, coordinates));
        }
    }

    void markSatFormAsCompleted() {
        ensureNotCompleted("Cannot mark SAT on completed installation");
        if (!this.satFormCompleted) {
            this.satFormCompleted = true;
            events.add(new SatFormCompleted(workOrderId));
        }
    }

    void complete() {
        ensureNotCompleted("Installation already completed");
        ensureInstallerAssigned("No installer assigned");
        ensureDeviceAssigned("No device assigned");
        ensure(this.bootConfirmed, "Boot notification not confirmed");
        ensure(this.gpsCoordinates != null, "GPS coordinates not captured");
        ensure(this.satFormCompleted, "SAT form not completed");
        this.status = COMPLETED;
        this.completedAt = Instant.now();
        events.add(new InstallationCompleted(workOrderId));
    }

    Prerequisites getFinalizationPrerequisites() {
        return new Prerequisites(
                installer != null,
                deviceId != null,
                bootConfirmed,
                gpsCoordinates != null,
                satFormCompleted
        );
    }

    public record Prerequisites(
            boolean installerAssigned,
            boolean deviceAssigned,
            boolean bootConfirmed,
            boolean gpsCaptured,
            boolean satFormCompleted
    ) {
        public boolean allMet() {
            return installerAssigned && deviceAssigned
                    && bootConfirmed && gpsCaptured && satFormCompleted;
        }
    }

    InstallationDetails toInstallationDetails() {
        return new InstallationDetails(
                workOrderId, status, installer, deviceId,
                bootNotification, bootConfirmed,
                gpsCoordinates, satFormCompleted,
                createdAt, assignedAt, completedAt
        );
    }

    private void ensureCanAssign(String message) {
        if (status == COMPLETED) throw new IllegalStateException(message);
    }

    private void ensureNotCompleted(String message) {
        if (status == COMPLETED) throw new IllegalStateException(message);
    }

    private void ensureInstallerAssigned(String message) {
        if (installer == null) throw new IllegalStateException(message);
    }

    private void ensureDeviceAssigned(String message) {
        if (deviceId == null) throw new IllegalStateException(message);
    }

    private void ensure(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
