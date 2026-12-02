package demo.hotrod.frontend;

import demo.hotrod.frontend.Clients.Customer;
import demo.hotrod.frontend.Clients.CustomerClient;
import demo.hotrod.frontend.Clients.Driver;
import demo.hotrod.frontend.Clients.DriverClient;
import demo.hotrod.frontend.Clients.Route;
import demo.hotrod.frontend.Clients.RouteClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DispatchServiceTest {

    private CustomerClient customers;
    private DriverClient drivers;
    private RouteClient routes;
    private DispatchService service;

    @BeforeEach
    void setUp() {
        customers = mock(CustomerClient.class);
        drivers = mock(DriverClient.class);
        routes = mock(RouteClient.class);
        service = new DispatchService(customers, drivers, routes);
    }

    @Test
    void dispatchesTheDriverWithTheShortestDrive() {
        when(customers.get("123")).thenReturn(new Customer("123", "Northside Bakery", "577,322"));
        when(drivers.nearest("577,322")).thenReturn(List.of(
                new Driver("HR-0001", "600,350"), new Driver("HR-0002", "570,320")));
        when(routes.route("600,350", "577,322")).thenReturn(new Route(162));
        when(routes.route("570,320", "577,322")).thenReturn(new Route(78));

        var d = service.dispatch("123");

        assertThat(d).isEqualTo(new DispatchService.Dispatch("123", "HR-0002", "570,320", 78));
    }

    @Test
    void aCustomerWithNoLocationIsADownstreamFailure() {
        when(customers.get("123")).thenReturn(new Customer("123", "Northside Bakery", null));

        assertThatThrownBy(() -> service.dispatch("123"))
                .isInstanceOf(DispatchService.DownstreamException.class)
                .hasMessageContaining("no location");
    }

    @Test
    void noDriversNearbyIsADownstreamFailure() {
        when(customers.get("123")).thenReturn(new Customer("123", "Northside Bakery", "577,322"));
        when(drivers.nearest("577,322")).thenReturn(List.of());

        assertThatThrownBy(() -> service.dispatch("123"))
                .isInstanceOf(DispatchService.DownstreamException.class);
    }
}
