package demo.hotrod.frontend;

import demo.hotrod.frontend.Clients.Customer;
import demo.hotrod.frontend.Clients.CustomerClient;
import demo.hotrod.frontend.Clients.Driver;
import demo.hotrod.frontend.Clients.DriverClient;
import demo.hotrod.frontend.Clients.RouteClient;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/** Customer → nearby drivers → drive time for each → the fastest one. */
@Service
public class DispatchService {

    public record Dispatch(String customerId, String driverId, String driverLocation, int etaSeconds) {}

    /** A dependency answered, but not with something dispatch can use. */
    public static class DownstreamException extends RuntimeException {
        public DownstreamException(String message) { super(message); }
    }

    private final CustomerClient customers;
    private final DriverClient drivers;
    private final RouteClient routes;

    public DispatchService(CustomerClient customers, DriverClient drivers, RouteClient routes) {
        this.customers = customers;
        this.drivers = drivers;
        this.routes = routes;
    }

    public Dispatch dispatch(String customerId) {
        Customer customer = customers.get(customerId);
        if (customer == null || customer.location() == null) {
            throw new DownstreamException("customer service returned no location for customer " + customerId);
        }

        List<Driver> nearby = drivers.nearest(customer.location());
        if (nearby.isEmpty()) {
            throw new DownstreamException("no drivers near " + customer.location());
        }

        record Candidate(Driver driver, int etaSeconds) {}
        Candidate best = nearby.stream()
                .map(d -> new Candidate(d, routes.route(d.location(), customer.location()).etaSeconds()))
                .min(Comparator.comparingInt(Candidate::etaSeconds))
                .orElseThrow();

        return new Dispatch(customerId, best.driver().driverId(), best.driver().location(), best.etaSeconds());
    }
}
