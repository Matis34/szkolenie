package devices.configuration.installation;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME)
@JsonSubTypes({
        @JsonSubTypes.Type(value = DomainEvent.InstallationCreated.class, name = "InstallationCreated_v1"),
        @JsonSubTypes.Type(value = DomainEvent.InstallerAssigned.class, name = "InstallerAssigned_v1"),
        @JsonSubTypes.Type(value = DomainEvent.DeviceAssigned.class, name = "DeviceAssigned_v1"),
        @JsonSubTypes.Type(value = DomainEvent.BootNotificationReceived.class, name = "BootNotificationReceived_v1"),
        @JsonSubTypes.Type(value = DomainEvent.BootConfirmed.class, name = "BootConfirmed_v1"),
        @JsonSubTypes.Type(value = DomainEvent.GpsCaptured.class, name = "GpsCaptured_v1"),
        @JsonSubTypes.Type(value = DomainEvent.SatFormCompleted.class, name = "SatFormCompleted_v1"),
        @JsonSubTypes.Type(value = DomainEvent.InstallationCompleted.class, name = "InstallationCompleted_v1"),
})
public interface DomainEvent {

    record InstallationCreated(String workOrderId) implements DomainEvent {
    }

    record InstallerAssigned(String workOrderId, Installer installer) implements DomainEvent {
    }

    record DeviceAssigned(String workOrderId, String deviceId) implements DomainEvent {
    }

    record BootNotificationReceived(String workOrderId, BootNotification notification) implements DomainEvent {
    }

    record BootConfirmed(String workOrderId, String deviceId) implements DomainEvent {
    }

    record GpsCaptured(String workOrderId, GpsCoordinates coordinates) implements DomainEvent {
    }

    record SatFormCompleted(String workOrderId) implements DomainEvent {
    }

    record InstallationCompleted(String workOrderId) implements DomainEvent {
    }
}
