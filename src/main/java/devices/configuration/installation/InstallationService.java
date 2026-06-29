package devices.configuration.installation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class InstallationService {

    private final InstallationRepository repository;

    @Transactional(readOnly = true)
    public Optional<InstallationDetails> getInstallation(String workOrderId) {
        return repository.get(workOrderId)
                .map(InstallationProcess::toInstallationDetails);
    }

    public InstallationDetails createInstallation(String workOrderId) {
        InstallationProcess process = InstallationProcess.newInstallation(workOrderId);
        repository.save(process);
        return process.toInstallationDetails();
    }

    public Optional<InstallationDetails> selfAssign(String workOrderId, Installer installer) {
        return repository.get(workOrderId)
                .map(process -> {
                    process.selfAssign(installer);
                    repository.save(process);
                    return process.toInstallationDetails();
                });
    }

    public Optional<InstallationDetails> reassignInstaller(String workOrderId, Installer installer) {
        return repository.get(workOrderId)
                .map(process -> {
                    process.reassignInstaller(installer);
                    repository.save(process);
                    return process.toInstallationDetails();
                });
    }

    public Optional<InstallationDetails> assignDevice(String workOrderId, String deviceId) {
        return repository.get(workOrderId)
                .map(process -> {
                    repository.findByDeviceId(deviceId)
                            .filter(other -> !other.workOrderId.equals(workOrderId))
                            .ifPresent(other -> {
                                throw new DeviceAlreadyAssignedException(deviceId, other.workOrderId);
                            });
                    process.assignDevice(deviceId);
                    repository.save(process);
                    return process.toInstallationDetails();
                });
    }

    public Optional<InstallationDetails> receiveBootNotification(String workOrderId, BootNotification notification) {
        return repository.get(workOrderId)
                .map(process -> {
                    if (process.deviceId != null && !process.deviceId.equals(notification.deviceId())) {
                        throw new DeviceMismatchException(process.deviceId, notification.deviceId());
                    }
                    process.receiveBootNotification(notification);
                    repository.save(process);
                    return process.toInstallationDetails();
                });
    }

    public Optional<InstallationDetails> captureGps(String workOrderId, GpsCoordinates coordinates) {
        return repository.get(workOrderId)
                .map(process -> {
                    process.captureGps(coordinates);
                    repository.save(process);
                    return process.toInstallationDetails();
                });
    }

    public Optional<InstallationDetails> markSatFormAsCompleted(String workOrderId) {
        return repository.get(workOrderId)
                .map(process -> {
                    process.markSatFormAsCompleted();
                    repository.save(process);
                    return process.toInstallationDetails();
                });
    }

    public Optional<InstallationDetails> finalize(String workOrderId) {
        return repository.get(workOrderId)
                .map(process -> {
                    var prereqs = process.getFinalizationPrerequisites();
                    if (!prereqs.allMet()) {
                        throw new FinalizationBlockedException(prereqs);
                    }
                    process.complete();
                    repository.save(process);
                    return process.toInstallationDetails();
                });
    }
}
