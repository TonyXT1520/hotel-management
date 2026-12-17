package vn.toan.hotel.auth;

import org.junit.jupiter.api.Test;
import vn.toan.hotel.AbstractIntegrationTest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Dùng RoleProbeController (chỉ có trong src/test) với token lấy qua đăng nhập thật. */
class RoleAuthorizationIntegrationTest extends AbstractIntegrationTest {

    private static final String OWNER_ENDPOINT = "/api/test/owner";
    private static final String RECEPTIONIST_ENDPOINT = "/api/test/receptionist";

    @Test
    void probeEndpointsWithoutTokenAre401() throws Exception {
        mockMvc.perform(get(OWNER_ENDPOINT)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(RECEPTIONIST_ENDPOINT)).andExpect(status().isUnauthorized());
    }

    @Test
    void receptionistIsForbiddenOnOwnerEndpointButAllowedOnOwn() throws Exception {
        String token = tokenForUserWithRoles("RECEPTIONIST");

        mockMvc.perform(get(OWNER_ENDPOINT).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(RECEPTIONIST_ENDPOINT).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void ownerIsNotImplicitlyAReceptionist() throws Exception {
        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get(OWNER_ENDPOINT).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get(RECEPTIONIST_ENDPOINT).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void userWithTwoRolesCanCallTheEndpointsOfBoth() throws Exception {
        String token = tokenForUserWithRoles("OWNER", "RECEPTIONIST");

        mockMvc.perform(get(OWNER_ENDPOINT).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get(RECEPTIONIST_ENDPOINT).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void userWithOnlyHousekeepingIsForbiddenOnBoth() throws Exception {
        String token = tokenForUserWithRoles("HOUSEKEEPING");

        mockMvc.perform(get(OWNER_ENDPOINT).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(RECEPTIONIST_ENDPOINT).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    private String tokenForUserWithRoles(String... roles) throws Exception {
        String email = uniqueEmail();
        createUser(createHotel("Khach san A"), createAccount(email, null, PASSWORD, "ACTIVE"), "ACTIVE", roles);
        return accessToken(email, PASSWORD, null);
    }
}
