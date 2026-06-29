package devices.configuration.installation;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequiredArgsConstructor
class InstallationController {

    private final InstallationService service;

    @GetMapping(path = "/installations/{workOrderId}", produces = APPLICATION_JSON_VALUE)
    InstallationResponse getInstallation(@PathVariable String workOrderId) {
        return service.getInstallation(workOrderId)
                .map(InstallationResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PatchMapping(path = "/installations/{workOrderId}",
            consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
    InstallationResponse patchInstallation(
            @PathVariable String workOrderId,
            @RequestBody @Valid InstallationCommand command,
            @AuthenticationPrincipal Jwt jwt) {
        var installer = installerFrom(jwt);
        return switch (command.action()) {
            case SELF_ASSIGN -> service.selfAssign(workOrderId, installer)
                    .map(InstallationResponse::from)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            case ASSIGN_DEVICE -> {
                var deviceId = command.deviceId();
                if (deviceId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "deviceId is required for ASSIGN_DEVICE");
                yield service.assignDevice(workOrderId, deviceId)
                        .map(InstallationResponse::from)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            }
            case CAPTURE_GPS -> {
                var coordinates = command.coordinates();
                if (coordinates == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "coordinates is required for CAPTURE_GPS");
                yield service.captureGps(workOrderId, coordinates)
                        .map(InstallationResponse::from)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            }
        };
    }

    @PostMapping(path = "/installations/{workOrderId}/boot",
            consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
    BootNotificationResponse postBootNotification(
            @PathVariable String workOrderId,
            @RequestBody @Valid BootNotificationRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        var details = service.receiveBootNotification(workOrderId, request.toDomain())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (details.bootConfirmed()) {
            return BootNotificationResponse.confirmed(
                    workOrderId, details.status(), details.bootNotification(),
                    jwt.getSubject());
        }
        return BootNotificationResponse.unconfirmed(
                workOrderId, details.status(), details.bootNotification());
    }

    @GetMapping(path = "/installations/{workOrderId}/boot", produces = APPLICATION_JSON_VALUE)
    BootStatusResponse getBootStatus(@PathVariable String workOrderId) {
        return service.getInstallation(workOrderId)
                .map(BootStatusResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping(path = "/installations/{workOrderId}/finalize", produces = APPLICATION_JSON_VALUE)
    FinalizeResponse postFinalize(@PathVariable String workOrderId) {
        return service.finalize(workOrderId)
                .map(FinalizeResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static Installer installerFrom(Jwt jwt) {
        return new Installer(jwt.getSubject(), jwt.getClaimAsString("preferred_username"));
    }
}
