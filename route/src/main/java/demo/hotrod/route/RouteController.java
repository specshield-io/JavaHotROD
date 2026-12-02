package demo.hotrod.route;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** GET /routes/{pickup}/{dropoff} — the contract is route/openapi.yaml. */
@RestController
public class RouteController {

    public record Route(String pickup, String dropoff, int etaSeconds) {}

    public record ApiError(String error) {}

    private static final Pattern LOCATION = Pattern.compile("^(\\d+),(\\d+)$");

    @GetMapping("/routes/{pickup}/{dropoff}")
    public ResponseEntity<?> route(@PathVariable String pickup, @PathVariable String dropoff) {
        Matcher from = LOCATION.matcher(pickup);
        Matcher to = LOCATION.matcher(dropoff);
        if (!from.matches() || !to.matches()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiError("pickup and dropoff must be \"x,y\""));
        }
        int distance = Math.abs(Integer.parseInt(from.group(1)) - Integer.parseInt(to.group(1)))
                + Math.abs(Integer.parseInt(from.group(2)) - Integer.parseInt(to.group(2)));
        return ResponseEntity.ok(new Route(pickup, dropoff, eta(distance)));
    }

    /** City blocks: a minute to get going, then two seconds a unit. */
    static int eta(int distance) {
        return 60 + 2 * distance;
    }
}
