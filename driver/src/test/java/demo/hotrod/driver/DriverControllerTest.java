package demo.hotrod.driver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DriverController.class)
class DriverControllerTest {

    @Autowired MockMvc mvc;

    @Test
    void returnsFiveDriversNearThePoint() throws Exception {
        mvc.perform(get("/drivers/nearest/577,322"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(DriverController.DRIVERS_RETURNED))
                .andExpect(jsonPath("$[0].driverId").exists())
                .andExpect(jsonPath("$[0].location").exists());
    }

    @Test
    void driversStayWithin50UnitsAndAreStableForAPoint() {
        var drivers = DriverController.nearby(577, 322);
        assertThat(drivers).isEqualTo(DriverController.nearby(577, 322));
        for (var d : drivers) {
            String[] xy = d.location().split(",");
            assertThat(Math.abs(Integer.parseInt(xy[0]) - 577)).isLessThanOrEqualTo(50);
            assertThat(Math.abs(Integer.parseInt(xy[1]) - 322)).isLessThanOrEqualTo(50);
        }
    }

    @Test
    void aMalformedLocationIs400() throws Exception {
        mvc.perform(get("/drivers/nearest/downtown"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
