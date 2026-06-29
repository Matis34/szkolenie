package devices.configuration.installation;

class DeviceMismatchException extends RuntimeException {

    final String assignedDeviceId;
    final String bootDeviceId;

    DeviceMismatchException(String assignedDeviceId, String bootDeviceId) {
        super("Boot notification device " + bootDeviceId
                + " does not match assigned device " + assignedDeviceId);
        this.assignedDeviceId = assignedDeviceId;
        this.bootDeviceId = bootDeviceId;
    }
}
