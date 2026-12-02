package demo.hotrod.route;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RouteController.class)
class RouteControllerTest {

    @Autowired MockMvc mvc;

    @Test
    void etaIsAMinutePlusTwoSecondsPerUnit() throws Exception {
        // |560-577| + |301-322| = 38 units → 60 + 76
        mvc.perform(get("/routes/560,301/577,322"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pickup").value("560,301"))
                .andExpect(jsonPath("$.dropoff").value("577,322"))
                .andExpect(jsonPath("$.etaSeconds").value(136));
    }

    @Test
    void aMalformedPointIs400() throws Exception {
        mvc.perform(get("/routes/here/577,322"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
