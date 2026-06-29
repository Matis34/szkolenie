package devices.configuration.installation;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class InstallationExceptionHandler {

    @ExceptionHandler(FinalizationBlockedException.class)
    ProblemDetail handleFinalizationBlocked(FinalizationBlockedException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("FINALIZATION_BLOCKED");
        problem.setDetail(ex.getMessage());
        problem.setProperty("details", new FinalizationBlockedDetails(ex.prerequisites));
        return problem;
    }

    @ExceptionHandler(DeviceAlreadyAssignedException.class)
    ProblemDetail handleDeviceAlreadyAssigned(DeviceAlreadyAssignedException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("DEVICE_ALREADY_ASSIGNED");
        problem.setDetail(ex.getMessage());
        return problem;
    }

    @ExceptionHandler(DeviceMismatchException.class)
    ProblemDetail handleDeviceMismatch(DeviceMismatchException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("DEVICE_MISMATCH");
        problem.setDetail(ex.getMessage());
        return problem;
    }

    record FinalizationBlockedDetails(
            boolean installerAssigned,
            boolean deviceAssigned,
            boolean bootConfirmed,
            boolean gpsCaptured,
            boolean satFormCompleted
    ) {
        FinalizationBlockedDetails(InstallationProcess.Prerequisites p) {
            this(p.installerAssigned(), p.deviceAssigned(),
                    p.bootConfirmed(), p.gpsCaptured(), p.satFormCompleted());
        }
    }
}
