package demo.hotrod.customer;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** GET /customers/{customerId} — the contract is customer/openapi.yaml. */
@RestController
public class CustomerController {

    public record Customer(String id, String name, String pickupPoint) {
        /** Deprecated alias of {@link #pickupPoint()}, kept so existing clients keep working. */
        @Deprecated
        @JsonProperty("location")
        public String location() {
            return pickupPoint;
        }
    }

    public record ApiError(String error) {}

    // Pickup points are "x,y" points on the demo city map.
    private static final Map<String, Customer> CUSTOMERS = Map.of(
            "123", new Customer("123", "Northside Bakery", "577,322"),
            "392", new Customer("392", "Harbor Florist", "211,653"),
            "731", new Customer("731", "Lantern Bookshop", "728,326"),
            "567", new Customer("567", "Copper Kettle Cafe", "1074,111"));

    @GetMapping("/customers/{customerId}")
    public ResponseEntity<?> getCustomer(@PathVariable String customerId) {
        Customer customer = CUSTOMERS.get(customerId);
        if (customer == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError("no customer with id " + customerId));
        }
        return ResponseEntity.ok(customer);
    }
}
