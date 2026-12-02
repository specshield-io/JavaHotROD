package demo.hotrod.frontend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;

/**
 * HTTP clients for the three services the frontend depends on.
 *
 * <p>The records are the frontend's own view of each response: only the fields
 * it reads. They are copied, not shared with the providers, as separately
 * deployed services would be, so a provider can change without this code
 * noticing at compile time.
 */
public final class Clients {

    private Clients() {}

    public record Customer(String id, String name, String location) {}

    public record Driver(String driverId, String location) {}

    public record Route(int etaSeconds) {}

    @Component
    public static class CustomerClient {
        private final RestClient http;

        public CustomerClient(RestClient.Builder builder, @Value("${hotrod.customer-url}") String url) {
            this.http = builder.baseUrl(url).build();
        }

        public Customer get(String customerId) {
            return http.get().uri("/customers/{id}", customerId).retrieve().body(Customer.class);
        }
    }

    @Component
    public static class DriverClient {
        private final RestClient http;

        public DriverClient(RestClient.Builder builder, @Value("${hotrod.driver-url}") String url) {
            this.http = builder.baseUrl(url).build();
        }

        public List<Driver> nearest(String location) {
            Driver[] drivers = http.get().uri("/drivers/nearest/{location}", location).retrieve().body(Driver[].class);
            return drivers == null ? List.of() : Arrays.asList(drivers);
        }
    }

    @Component
    public static class RouteClient {
        private final RestClient http;

        public RouteClient(RestClient.Builder builder, @Value("${hotrod.route-url}") String url) {
            this.http = builder.baseUrl(url).build();
        }

        public Route route(String pickup, String dropoff) {
            return http.get().uri("/routes/{pickup}/{dropoff}", pickup, dropoff).retrieve().body(Route.class);
        }
    }
}
