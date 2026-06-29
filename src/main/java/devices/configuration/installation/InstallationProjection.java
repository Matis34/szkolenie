package devices.configuration.installation;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@Transactional
@AllArgsConstructor
class InstallationProjection {

    private final InstallationReadsRepository repository;

    @EventListener
    public void handle(DomainEvent.InstallationCreated event) {
        var entity = new InstallationReadsEntity(event.workOrderId());
        entity.status = InstallationStatus.PENDING;
        entity.createdAt = Instant.now();
        repository.save(entity);
    }

    @EventListener
    public void handle(DomainEvent.InstallerAssigned event) {
        repository.findById(event.workOrderId()).ifPresent(entity -> {
            entity.status = InstallationStatus.ASSIGNED;
            entity.installerName = event.installer().name();
            repository.save(entity);
        });
    }

    @EventListener
    public void handle(DomainEvent.DeviceAssigned event) {
        repository.findById(event.workOrderId()).ifPresent(entity -> {
            entity.status = InstallationStatus.IN_PROGRESS;
            repository.save(entity);
        });
    }

    @EventListener
    public void handle(DomainEvent.BootConfirmed event) {
        repository.findById(event.workOrderId()).ifPresent(entity -> {
            entity.status = InstallationStatus.DEVICE_CONFIRMED;
            repository.save(entity);
        });
    }

    @EventListener
    public void handle(DomainEvent.InstallationCompleted event) {
        repository.findById(event.workOrderId()).ifPresent(entity -> {
            entity.status = InstallationStatus.COMPLETED;
            repository.save(entity);
        });
    }

    @Transactional(readOnly = true)
    public Page<InstallationSummary> findAll(Pageable pageable) {
        return repository.findAll(pageable)
                .map(entity -> new InstallationSummary(
                        entity.workOrderId, entity.status,
                        entity.installerName, entity.createdAt));
    }

    @Repository
    interface InstallationReadsRepository
            extends CrudRepository<InstallationReadsEntity, String>,
            PagingAndSortingRepository<InstallationReadsEntity, String> {
    }

    @Data
    @Entity
    @DynamicUpdate
    @Table(name = "installation_reads")
    @NoArgsConstructor
    @AllArgsConstructor
    static class InstallationReadsEntity {

        @Id
        private String workOrderId;
        @Version
        private Long version;
        private InstallationStatus status;
        private String installerName;
        private Instant createdAt;

        InstallationReadsEntity(String workOrderId) {
            this.workOrderId = workOrderId;
        }
    }
}
