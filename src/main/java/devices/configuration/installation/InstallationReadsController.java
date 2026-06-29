package devices.configuration.installation;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequiredArgsConstructor
class InstallationReadsController {

    private final InstallationProjection projection;

    @GetMapping(path = "/installations", params = {"page", "size"},
            produces = APPLICATION_JSON_VALUE)
    Page<InstallationSummary> list(Pageable pageable) {
        return projection.findAll(pageable);
    }
}
