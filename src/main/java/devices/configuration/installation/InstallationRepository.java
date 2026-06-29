package devices.configuration.installation;

import java.util.Optional;

interface InstallationRepository {

    Optional<InstallationProcess> get(String workOrderId);

    Optional<InstallationProcess> findByDeviceId(String deviceId);

    void save(InstallationProcess installation);
}
