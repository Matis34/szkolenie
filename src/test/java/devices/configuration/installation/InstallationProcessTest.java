package devices.configuration.installation;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static devices.configuration.installation.DomainEvent.*;
import static devices.configuration.installation.InstallationDetailsAssert.assertThat;
import static devices.configuration.installation.InstallationFixture.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InstallationProcessTest {

    @Nested
    class Creation {

        @Test
        void newInstallationHasPendingStatus() {
            InstallationProcess process = givenPendingInstallation();
            assertThat(process.toInstallationDetails())
                    .hasStatus(InstallationStatus.PENDING)
                    .hasNoInstaller()
                    .hasNoDevice()
                    .hasNoGpsCoordinates()
                    .hasNoBootNotification()
                    .hasSatFormCompleted(false)
                    .hasCreatedAt()
                    .hasNoAssignedAt()
                    .hasNoCompletedAt();
        }

        @Test
        void newInstallationEmitsInstallationCreatedEvent() {
            InstallationProcess process = givenPendingInstallation();
            assertThat(process.events)
                    .hasSize(1)
                    .first()
                    .isInstanceOf(InstallationCreated.class);
        }
    }

    @Nested
    class SelfAssign {

        @Test
        void assignsInstallerAndChangesStatus() {
            InstallationProcess process = givenPendingInstallation();
            process.selfAssign(installer());
            assertThat(process.toInstallationDetails())
                    .hasStatus(InstallationStatus.ASSIGNED)
                    .hasInstaller(installer())
                    .hasAssignedAt();
        }

        @Test
        void emitsInstallerAssignedEvent() {
            InstallationProcess process = givenPendingInstallation();
            process.selfAssign(installer());
            assertThat(process.events)
                    .anySatisfy(event -> assertThat(event)
                            .isInstanceOf(InstallerAssigned.class)
                            .satisfies(e -> {
                                var assigned = (InstallerAssigned) e;
                                assertThat(assigned.installer()).isEqualTo(installer());
                            }));
        }

        @Test
        void failsWhenAlreadyCompleted() {
            InstallationProcess process = givenCompletedInstallation();
            assertThatThrownBy(() -> process.selfAssign(installer()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("completed");
        }

        @Test
        void failsWhenAlreadyAssigned() {
            InstallationProcess process = givenAssignedInstallation();
            assertThatThrownBy(() -> process.selfAssign(otherInstaller()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("PENDING");
        }

        @Test
        void isIdempotentWhenSameInstaller() {
            InstallationProcess process = givenPendingInstallation();
            process.selfAssign(installer());
            int eventCount = process.events.size();
            process.selfAssign(installer());
            assertThat(process.events).hasSize(eventCount);
        }
    }

    @Nested
    class ReassignInstaller {

        @Test
        void changesInstallerOnAssignedInstallation() {
            InstallationProcess process = givenAssignedInstallation();
            process.reassignInstaller(otherInstaller());
            assertThat(process.toInstallationDetails())
                    .hasInstaller(otherInstaller())
                    .hasStatus(InstallationStatus.ASSIGNED);
        }

        @Test
        void changesInstallerOnInProgressInstallation() {
            InstallationProcess process = givenInProgressInstallation();
            process.reassignInstaller(otherInstaller());
            assertThat(process.toInstallationDetails())
                    .hasInstaller(otherInstaller())
                    .hasStatus(InstallationStatus.IN_PROGRESS);
        }

        @Test
        void assignsInstallerFromPending() {
            InstallationProcess process = givenPendingInstallation();
            process.reassignInstaller(installer());
            assertThat(process.toInstallationDetails())
                    .hasInstaller(installer())
                    .hasStatus(InstallationStatus.ASSIGNED);
        }

        @Test
        void failsWhenCompleted() {
            InstallationProcess process = givenCompletedInstallation();
            assertThatThrownBy(() -> process.reassignInstaller(installer()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("completed");
        }

        @Test
        void emitsEvent() {
            InstallationProcess process = givenAssignedInstallation();
            process.reassignInstaller(otherInstaller());
            assertThat(process.events)
                    .anySatisfy(event -> assertThat(event)
                            .isInstanceOf(InstallerAssigned.class)
                            .satisfies(e -> {
                                var assigned = (InstallerAssigned) e;
                                assertThat(assigned.installer()).isEqualTo(otherInstaller());
                            }));
        }
    }

    @Nested
    class AssignDevice {

        @Test
        void assignsDeviceAndChangesStatus() {
            InstallationProcess process = givenAssignedInstallation();
            process.assignDevice(deviceId());
            assertThat(process.toInstallationDetails())
                    .hasStatus(InstallationStatus.IN_PROGRESS)
                    .hasDeviceId(deviceId());
        }

        @Test
        void emitsDeviceAssignedEvent() {
            InstallationProcess process = givenAssignedInstallation();
            process.assignDevice(deviceId());
            assertThat(process.events)
                    .anySatisfy(event -> assertThat(event)
                            .isInstanceOf(DeviceAssigned.class)
                            .satisfies(e -> {
                                var assigned = (DeviceAssigned) e;
                                assertThat(assigned.deviceId()).isEqualTo(deviceId());
                            }));
        }

        @Test
        void failsWhenNoInstallerAssigned() {
            InstallationProcess process = givenPendingInstallation();
            assertThatThrownBy(() -> process.assignDevice(deviceId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("installer");
        }

        @Test
        void failsWhenCompleted() {
            InstallationProcess process = givenCompletedInstallation();
            assertThatThrownBy(() -> process.assignDevice(deviceId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("completed");
        }

        @Test
        void overwritesPreviousDevice() {
            InstallationProcess process = givenAssignedInstallation();
            process.assignDevice(deviceId());
            process.assignDevice(otherDeviceId());
            assertThat(process.toInstallationDetails())
                    .hasDeviceId(otherDeviceId());
        }

        @Test
        void reassignDeviceResetsBootConfirmation() {
            InstallationProcess process = givenAssignedInstallation();
            process.assignDevice(deviceId());
            process.receiveBootNotification(bootNotification());
            assertThat(process.toInstallationDetails().bootConfirmed()).isTrue();
            process.assignDevice(otherDeviceId());
            assertThat(process.toInstallationDetails())
                    .hasDeviceId(otherDeviceId())
                    .hasBootConfirmed(false)
                    .hasNoBootNotification();
        }

        @Test
        void isIdempotentWhenSameDevice() {
            InstallationProcess process = givenAssignedInstallation();
            process.assignDevice(deviceId());
            int eventCount = process.events.size();
            process.assignDevice(deviceId());
            assertThat(process.events).hasSize(eventCount);
        }
    }

    @Nested
    class BootNotification {

        @Test
        void storesNotification() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(bootNotification());
            assertThat(process.toInstallationDetails())
                    .hasBootNotification(bootNotification());
        }

        @Test
        void autoConfirmsWhenDeviceIdMatches() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(bootNotification());
            assertThat(process.toInstallationDetails())
                    .hasBootConfirmed(true);
        }

        @Test
        void autoConfirmEmitsBootConfirmedEvent() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(bootNotification());
            assertThat(process.events)
                    .anySatisfy(event -> assertThat(event)
                            .isInstanceOf(BootConfirmed.class));
        }

        @Test
        void doesNotConfirmWhenDeviceIdMismatch() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(
                    bootNotificationForDevice(otherDeviceId()));
            assertThat(process.toInstallationDetails())
                    .hasBootNotification(bootNotificationForDevice(otherDeviceId()))
                    .hasBootConfirmed(false);
        }

        @Test
        void emitsBootNotificationReceivedEvent() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(bootNotification());
            assertThat(process.events)
                    .anySatisfy(event -> assertThat(event)
                            .isInstanceOf(BootNotificationReceived.class));
        }

        @Test
        void failsWhenNoDeviceAssigned() {
            InstallationProcess process = givenAssignedInstallation();
            assertThatThrownBy(() -> process.receiveBootNotification(bootNotification()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("device");
        }

        @Test
        void failsWhenCompleted() {
            InstallationProcess process = givenCompletedInstallation();
            assertThatThrownBy(() -> process.receiveBootNotification(bootNotification()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("completed");
        }

        @Test
        void overwritesPreviousNotification() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(
                    bootNotificationForDevice(otherDeviceId()));
            process.receiveBootNotification(bootNotification());
            assertThat(process.toInstallationDetails())
                    .hasBootNotification(bootNotification())
                    .hasBootConfirmed(true);
        }
    }

    @Nested
    class CaptureGps {

        @Test
        void storesCoordinates() {
            InstallationProcess process = givenInProgressInstallation();
            process.captureGps(gpsCoordinates());
            assertThat(process.toInstallationDetails())
                    .hasGpsCoordinates(gpsCoordinates());
        }

        @Test
        void emitsGpsCapturedEvent() {
            InstallationProcess process = givenInProgressInstallation();
            process.captureGps(gpsCoordinates());
            assertThat(process.events)
                    .anySatisfy(event -> assertThat(event)
                            .isInstanceOf(GpsCaptured.class));
        }

        @Test
        void overwritesPreviousCoordinates() {
            InstallationProcess process = givenInProgressInstallation();
            process.captureGps(otherGpsCoordinates());
            process.captureGps(gpsCoordinates());
            assertThat(process.toInstallationDetails())
                    .hasGpsCoordinates(gpsCoordinates());
        }

        @Test
        void failsWhenCompleted() {
            InstallationProcess process = givenCompletedInstallation();
            assertThatThrownBy(() -> process.captureGps(gpsCoordinates()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("completed");
        }

        @Test
        void isIdempotentWhenSameCoordinates() {
            InstallationProcess process = givenInProgressInstallation();
            process.captureGps(gpsCoordinates());
            int eventCount = process.events.size();
            process.captureGps(gpsCoordinates());
            assertThat(process.events).hasSize(eventCount);
        }
    }

    @Nested
    class SatForm {

        @Test
        void marksAsCompleted() {
            InstallationProcess process = givenInProgressInstallation();
            process.markSatFormAsCompleted();
            assertThat(process.toInstallationDetails())
                    .hasSatFormCompleted(true);
        }

        @Test
        void emitsSatFormCompletedEvent() {
            InstallationProcess process = givenInProgressInstallation();
            process.markSatFormAsCompleted();
            assertThat(process.events)
                    .anySatisfy(event -> assertThat(event)
                            .isInstanceOf(SatFormCompleted.class));
        }

        @Test
        void failsWhenCompleted() {
            InstallationProcess process = givenCompletedInstallation();
            assertThatThrownBy(() -> process.markSatFormAsCompleted())
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("completed");
        }

        @Test
        void isIdempotent() {
            InstallationProcess process = givenInProgressInstallation();
            process.markSatFormAsCompleted();
            int eventCount = process.events.size();
            process.markSatFormAsCompleted();
            assertThat(process.events).hasSize(eventCount);
        }
    }

    @Nested
    class Finalize {

        @Test
        void completesWhenAllPrerequisitesMet() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(bootNotification());
            process.captureGps(gpsCoordinates());
            process.markSatFormAsCompleted();
            process.complete();
            assertThat(process.toInstallationDetails())
                    .hasStatus(InstallationStatus.COMPLETED)
                    .hasCompletedAt();
        }

        @Test
        void emitsInstallationCompletedEvent() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(bootNotification());
            process.captureGps(gpsCoordinates());
            process.markSatFormAsCompleted();
            process.complete();
            assertThat(process.events)
                    .anySatisfy(event -> assertThat(event)
                            .isInstanceOf(InstallationCompleted.class));
        }

        @Test
        void failsWhenNoInstallerAssigned() {
            InstallationProcess process = givenPendingInstallation();
            assertThatThrownBy(process::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("installer");
        }

        @Test
        void failsWhenNoDeviceAssigned() {
            InstallationProcess process = givenAssignedInstallation();
            assertThatThrownBy(process::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("device");
        }

        @Test
        void failsWhenBootNotConfirmed() {
            InstallationProcess process = givenInProgressInstallation();
            process.captureGps(gpsCoordinates());
            process.markSatFormAsCompleted();
            assertThatThrownBy(process::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Boot");
        }

        @Test
        void failsWhenBootNotificationDeviceMismatch() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(
                    bootNotificationForDevice(otherDeviceId()));
            process.captureGps(gpsCoordinates());
            process.markSatFormAsCompleted();
            assertThatThrownBy(process::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Boot");
        }

        @Test
        void failsWhenGpsNotCaptured() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(bootNotification());
            process.markSatFormAsCompleted();
            assertThatThrownBy(process::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("GPS");
        }

        @Test
        void failsWhenSatFormNotCompleted() {
            InstallationProcess process = givenInProgressInstallation();
            process.receiveBootNotification(bootNotification());
            process.captureGps(gpsCoordinates());
            assertThatThrownBy(process::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("SAT");
        }

        @Test
        void failsWhenAlreadyCompleted() {
            InstallationProcess process = givenCompletedInstallation();
            assertThatThrownBy(process::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("already completed");
        }
    }

    @Nested
    class Snapshot {

        @Test
        void toInstallationDetailsReflectsCurrentState() {
            InstallationProcess process = givenCompletedInstallation();
            InstallationDetails details = process.toInstallationDetails();
            assertThat(details)
                    .hasStatus(InstallationStatus.COMPLETED)
                    .hasInstaller(installer())
                    .hasDeviceId(deviceId())
                    .hasBootConfirmed(true)
                    .hasGpsCoordinates(gpsCoordinates())
                    .hasSatFormCompleted(true)
                    .hasCreatedAt()
                    .hasAssignedAt()
                    .hasCompletedAt();
        }
    }
}
