package vn.toan.hotel.common.error;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import vn.toan.hotel.AbstractIntegrationTest;

public class ErrorHandlingIntegrationTest extends AbstractIntegrationTest {
    @Test
    void notFound_traVeProblemDetail_khongLoId() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/not-found")
                .header("Authorization", "Bearer " + token))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail")
                .value("Không tìm thấy phòng"))
            .andExpect(content().string(
                not(containsString("id=5"))));
    }

    @Test
    void loiBatNgo_tra500_coErrorId_khongLoMessage() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/boom")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errorId").exists())
            .andExpect(content().string(
                not(containsString("bi-mat-123"))));
    }

    private String tokenForUserWithRoles(String... roles)
        throws Exception {

        String email = uniqueEmail();

        createUser(
            createHotel("Khach san A"),
            createAccount(email, null, PASSWORD, "ACTIVE"),
            "ACTIVE",
            roles
        );

        return accessToken(email, PASSWORD, null);
    }
}
