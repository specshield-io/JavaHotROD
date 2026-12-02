package demo.hotrod.frontend;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

/** GET /dispatch/{customerId} — the contract is frontend/openapi.yaml. */
@RestController
public class DispatchController {

    private static final Logger log = LoggerFactory.getLogger(DispatchController.class);

    public record ApiError(String error) {}

    private final DispatchService dispatch;

    public DispatchController(DispatchService dispatch) {
        this.dispatch = dispatch;
    }

    @GetMapping("/dispatch/{customerId}")
    public DispatchService.Dispatch dispatch(@PathVariable String customerId) {
        return dispatch.dispatch(customerId);
    }

    @ExceptionHandler(HttpClientErrorException.NotFound.class)
    ResponseEntity<ApiError> unknownCustomer(HttpClientErrorException.NotFound e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("no such customer"));
    }

    @ExceptionHandler({DispatchService.DownstreamException.class, RestClientException.class})
    ResponseEntity<ApiError> downstream(RuntimeException e) {
        log.warn("dispatch failed: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ApiError(e.getMessage()));
    }
}
