package demo.hotrod.driver;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** GET /drivers/nearest/{location} — the contract is driver/openapi.yaml. */
@RestController
public class DriverController {

    public record Driver(String driverId, String location) {}

    public record ApiError(String error) {}

    static final int DRIVERS_RETURNED = 5;
    private static final Pattern LOCATION = Pattern.compile("^(\\d+),(\\d+)$");

    @GetMapping("/drivers/nearest/{location}")
    public ResponseEntity<?> nearest(@PathVariable String location) {
        Matcher m = LOCATION.matcher(location);
        if (!m.matches()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiError("location must be \"x,y\", got \"" + location + "\""));
        }
        return ResponseEntity.ok(nearby(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))));
    }

    /** Drivers within 50 units of the point; seeded by it, so a location always gets the same drivers. */
    static List<Driver> nearby(int x, int y) {
        Random random = new Random(31L * x + y);
        List<Driver> drivers = new ArrayList<>();
        for (int i = 0; i < DRIVERS_RETURNED; i++) {
            String id = String.format("HR-%04d", random.nextInt(10_000));
            int dx = Math.max(0, x + random.nextInt(101) - 50);
            int dy = Math.max(0, y + random.nextInt(101) - 50);
            drivers.add(new Driver(id, dx + "," + dy));
        }
        return drivers;
    }
}
