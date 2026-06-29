package devices.configuration.installation;

import org.assertj.core.api.AbstractAssert;
import org.assertj.core.api.Assertions;

public class InstallationDetailsAssert
        extends AbstractAssert<InstallationDetailsAssert, InstallationDetails> {

    private InstallationDetailsAssert(InstallationDetails actual) {
        super(actual, InstallationDetailsAssert.class);
    }

    public static InstallationDetailsAssert assertThat(InstallationDetails actual) {
        return new InstallationDetailsAssert(actual);
    }

    public InstallationDetailsAssert hasStatus(InstallationStatus expected) {
        Assertions.assertThat(actual.status()).isEqualTo(expected);
        return this;
    }

    public InstallationDetailsAssert hasInstaller(Installer expected) {
        Assertions.assertThat(actual.installer()).isEqualTo(expected);
        return this;
    }

    public InstallationDetailsAssert hasNoInstaller() {
        Assertions.assertThat(actual.installer()).isNull();
        return this;
    }

    public InstallationDetailsAssert hasDeviceId(String expected) {
        Assertions.assertThat(actual.deviceId()).isEqualTo(expected);
        return this;
    }

    public InstallationDetailsAssert hasNoDevice() {
        Assertions.assertThat(actual.deviceId()).isNull();
        return this;
    }

    public InstallationDetailsAssert hasBootConfirmed(boolean expected) {
        Assertions.assertThat(actual.bootConfirmed()).isEqualTo(expected);
        return this;
    }

    public InstallationDetailsAssert hasBootNotification(BootNotification expected) {
        Assertions.assertThat(actual.bootNotification()).isEqualTo(expected);
        return this;
    }

    public InstallationDetailsAssert hasNoBootNotification() {
        Assertions.assertThat(actual.bootNotification()).isNull();
        return this;
    }

    public InstallationDetailsAssert hasGpsCoordinates(GpsCoordinates expected) {
        Assertions.assertThat(actual.gpsCoordinates()).isEqualTo(expected);
        return this;
    }

    public InstallationDetailsAssert hasNoGpsCoordinates() {
        Assertions.assertThat(actual.gpsCoordinates()).isNull();
        return this;
    }

    public InstallationDetailsAssert hasSatFormCompleted(boolean expected) {
        Assertions.assertThat(actual.satFormCompleted()).isEqualTo(expected);
        return this;
    }

    public InstallationDetailsAssert hasCreatedAt() {
        Assertions.assertThat(actual.createdAt()).isNotNull();
        return this;
    }

    public InstallationDetailsAssert hasAssignedAt() {
        Assertions.assertThat(actual.assignedAt()).isNotNull();
        return this;
    }

    public InstallationDetailsAssert hasNoAssignedAt() {
        Assertions.assertThat(actual.assignedAt()).isNull();
        return this;
    }

    public InstallationDetailsAssert hasCompletedAt() {
        Assertions.assertThat(actual.completedAt()).isNotNull();
        return this;
    }

    public InstallationDetailsAssert hasNoCompletedAt() {
        Assertions.assertThat(actual.completedAt()).isNull();
        return this;
    }
}
