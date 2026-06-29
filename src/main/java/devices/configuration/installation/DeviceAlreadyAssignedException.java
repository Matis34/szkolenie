package devices.configuration.installation;

class DeviceAlreadyAssignedException extends RuntimeException {

    final String deviceId;
    final String existingWorkOrderId;

    DeviceAlreadyAssignedException(String deviceId, String existingWorkOrderId) {
        super("Device " + deviceId + " is already assigned to work order " + existingWorkOrderId);
        this.deviceId = deviceId;
        this.existingWorkOrderId = existingWorkOrderId;
    }
}
