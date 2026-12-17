package vn.toan.hotel.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.ResultActions;
import vn.toan.hotel.AbstractIntegrationTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginIntegrationTest extends AbstractIntegrationTest {

    private static final String GENERIC_401 = "Thông tin đăng nhập không đúng";

    // ---------- Đăng nhập thành công ----------

    @Test
    void loginWithEmailReturnsBearerToken() throws Exception {
        long hotel = createHotel("Khach san A");
        String email = uniqueEmail();
        long account = createAccount(email, null, PASSWORD, "ACTIVE");
        createUser(hotel, account, "ACTIVE", "RECEPTIONIST");

        // Chuẩn hóa: gõ hoa và thừa khoảng trắng vẫn khớp email đã lưu (chữ thường).
        String body = bodyOf(login("  " + email.toUpperCase() + " ", PASSWORD, null).andExpect(status().isOk()));

        assertThat(JsonPath.<String>read(body, "$.tokenType")).isEqualTo("Bearer");
        assertThat(JsonPath.<Integer>read(body, "$.expiresIn")).isEqualTo(900);
        assertThat(JsonPath.<String>read(body, "$.accessToken")).isNotBlank();
    }

    @Test
    void loginWithPlus84PhoneMatchesStoredLocalFormat() throws Exception {
        long hotel = createHotel("Khach san A");
        String phone = uniquePhone();                         // dạng 09xxxxxxxx
        long account = createAccount(null, phone, PASSWORD, "ACTIVE");
        createUser(hotel, account, "ACTIVE", "RECEPTIONIST");

        String plus84 = "+84 " + phone.substring(1, 4) + " " + phone.substring(4);

        login(plus84, PASSWORD, null).andExpect(status().isOk());
    }

    @Test
    void tokenHasExactlyTheExpectedHeaderAndClaims() throws Exception {
        long hotel = createHotel("Khach san A");
        String email = uniqueEmail();
        long account = createAccount(email, uniquePhone(), PASSWORD, "ACTIVE");
        long user = createUser(hotel, account, "ACTIVE", "RECEPTIONIST", "HOUSEKEEPING");

        Jwt jwt = jwtDecoder.decode(accessToken(email, PASSWORD, null));

        assertThat(jwt.getHeaders().get("alg")).isEqualTo("HS256");
        // Chỉ 5 claim: không email, SĐT, tên.
        assertThat(jwt.getClaims().keySet()).isEqualTo(Set.of("sub", "hotel_id", "roles", "iat", "exp"));
        assertThat(jwt.getSubject()).isEqualTo(String.valueOf(user));
        assertThat(((Number) jwt.getClaim("hotel_id")).longValue()).isEqualTo(hotel);
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("HOUSEKEEPING", "RECEPTIONIST");
        assertThat(jwt.getExpiresAt().getEpochSecond() - jwt.getIssuedAt().getEpochSecond()).isEqualTo(900);
    }

    @Test
    void activeUserWithoutRolesGetsTokenWithEmptyRoles() throws Exception {
        long hotel = createHotel("Khach san A");
        String email = uniqueEmail();
        createUser(hotel, createAccount(email, null, PASSWORD, "ACTIVE"), "ACTIVE");

        Jwt jwt = jwtDecoder.decode(accessToken(email, PASSWORD, null));

        assertThat(jwt.getClaimAsStringList("roles")).isEmpty();
    }

    @Test
    void singlePlaceWithMatchingHotelIdIsAccepted() throws Exception {
        long hotel = createHotel("Khach san A");
        String email = uniqueEmail();
        createUser(hotel, createAccount(email, null, PASSWORD, "ACTIVE"), "ACTIVE", "OWNER");

        login(email, PASSWORD, hotel).andExpect(status().isOk());
    }

    // ---------- Thất bại: cùng một 401, cùng một body ----------

    @Test
    void everyFailureReasonGivesTheSame401() throws Exception {
        long hotel = createHotel("Khach san A");
        List<String> bodies = new ArrayList<>();

        // 1. sai mật khẩu
        String okEmail = uniqueEmail();
        createUser(hotel, createAccount(okEmail, null, PASSWORD, "ACTIVE"), "ACTIVE", "OWNER");
        bodies.add(unauthorizedBody(login(okEmail, "sai-mat-khau", null)));

        // 2. không có tài khoản
        bodies.add(unauthorizedBody(login(uniqueEmail(), PASSWORD, null)));

        // 3. account LOCKED (mật khẩu đúng)
        String lockedAccount = uniqueEmail();
        createUser(hotel, createAccount(lockedAccount, null, PASSWORD, "LOCKED"), "ACTIVE", "OWNER");
        bodies.add(unauthorizedBody(login(lockedAccount, PASSWORD, null)));

        // 4. users LOCKED (mật khẩu đúng)
        String lockedUser = uniqueEmail();
        createUser(hotel, createAccount(lockedUser, null, PASSWORD, "ACTIVE"), "LOCKED", "OWNER");
        bodies.add(unauthorizedBody(login(lockedUser, PASSWORD, null)));

        // 5. account đúng nhưng chưa làm ở đâu cả
        String noUser = uniqueEmail();
        createAccount(noUser, null, PASSWORD, "ACTIVE");
        bodies.add(unauthorizedBody(login(noUser, PASSWORD, null)));

        // 6. hotelId không phải nơi đang làm
        long otherHotel = createHotel("Khach san khac");
        bodies.add(unauthorizedBody(login(okEmail, PASSWORD, otherHotel)));

        assertThat(bodies).hasSize(6).allMatch(bodies.get(0)::equals);
        assertThat(JsonPath.<String>read(bodies.get(0), "$.detail")).isEqualTo(GENERIC_401);
        assertThat(JsonPath.<Integer>read(bodies.get(0), "$.status")).isEqualTo(401);
    }

    @Test
    void unknownAccountStillRunsBcryptExactlyOnce() throws Exception {
        Mockito.clearInvocations(passwordEncoder);

        login(uniqueEmail(), "mat-khau-bat-ky", null).andExpect(status().isUnauthorized());

        verify(passwordEncoder, times(1)).matches(eq("mat-khau-bat-ky"), anyString());
    }

    @Test
    void wrongPasswordOnMultiPlaceAccountIs401NotAHotelList() throws Exception {
        String email = uniqueEmail();
        long account = createAccount(email, null, PASSWORD, "ACTIVE");
        createUser(createHotel("A"), account, "ACTIVE", "OWNER");
        createUser(createHotel("B"), account, "ACTIVE", "OWNER");

        login(email, "sai-mat-khau", null).andExpect(status().isUnauthorized());
    }

    @Test
    void singlePlaceWithWrongHotelIdIs401() throws Exception {
        String email = uniqueEmail();
        createUser(createHotel("A"), createAccount(email, null, PASSWORD, "ACTIVE"), "ACTIVE", "OWNER");
        long notMine = createHotel("B");

        login(email, PASSWORD, notMine).andExpect(status().isUnauthorized());
    }

    // ---------- Làm ở nhiều khách sạn ----------

    @Test
    void multiplePlacesWithoutHotelIdGives409AndNoToken() throws Exception {
        String email = uniqueEmail();
        long account = createAccount(email, null, PASSWORD, "ACTIVE");
        long hotelA = createHotel("Alpha");
        long hotelB = createHotel("Beta");
        createUser(hotelA, account, "ACTIVE", "OWNER");
        createUser(hotelB, account, "ACTIVE", "RECEPTIONIST");

        String body = bodyOf(login(email, PASSWORD, null).andExpect(status().isConflict()));

        assertThat(JsonPath.<Integer>read(body, "$.status")).isEqualTo(409);
        assertThat(JsonPath.<String>read(body, "$.detail")).isEqualTo("Vui lòng chọn khách sạn");
        assertThat(JsonPath.<List<Integer>>read(body, "$.hotels[*].hotelId"))
                .extracting(Number::longValue).containsExactlyInAnyOrder(hotelA, hotelB);
        assertThat(JsonPath.<List<String>>read(body, "$.hotels[*].hotelName"))
                .hasSize(2).allMatch(name -> name.startsWith("Alpha") || name.startsWith("Beta"));
        assertThat(body).doesNotContain("accessToken");
    }

    @Test
    void multiplePlacesWithHotelIdGetsTokenForThatHotelAndItsRoles() throws Exception {
        String email = uniqueEmail();
        long account = createAccount(email, null, PASSWORD, "ACTIVE");
        long hotelA = createHotel("Alpha");
        long hotelB = createHotel("Beta");
        createUser(hotelA, account, "ACTIVE", "OWNER");
        long userB = createUser(hotelB, account, "ACTIVE", "RECEPTIONIST");

        Jwt jwt = jwtDecoder.decode(accessToken(email, PASSWORD, hotelB));

        assertThat(((Number) jwt.getClaim("hotel_id")).longValue()).isEqualTo(hotelB);
        assertThat(jwt.getSubject()).isEqualTo(String.valueOf(userB));
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("RECEPTIONIST");
    }

    @Test
    void hotelIdWhereThePersonDoesNotWorkIs401() throws Exception {
        String email = uniqueEmail();
        long account = createAccount(email, null, PASSWORD, "ACTIVE");
        createUser(createHotel("Alpha"), account, "ACTIVE", "OWNER");
        createUser(createHotel("Beta"), account, "ACTIVE", "OWNER");
        long stranger = createHotel("Gamma");

        login(email, PASSWORD, stranger).andExpect(status().isUnauthorized());
    }

    @Test
    void lockedPlaceIsIgnoredAndCannotBeSelected() throws Exception {
        String email = uniqueEmail();
        long account = createAccount(email, null, PASSWORD, "ACTIVE");
        long active = createHotel("Alpha");
        long locked = createHotel("Beta");
        createUser(active, account, "ACTIVE", "OWNER");
        createUser(locked, account, "LOCKED", "OWNER");

        // Không gửi hotelId: chỉ còn 1 nơi ACTIVE nên vào thẳng nơi đó.
        Jwt jwt = jwtDecoder.decode(accessToken(email, PASSWORD, null));
        assertThat(((Number) jwt.getClaim("hotel_id")).longValue()).isEqualTo(active);

        // Chọn đúng nơi đã bị khóa: 401.
        login(email, PASSWORD, locked).andExpect(status().isUnauthorized());
    }

    // ---------- Request sai định dạng ----------

    @Test
    void missingOrBlankFieldsGive400() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"a@b.vn\"}")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"  \",\"password\":\"x\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonGives400WithGenericBodyThatDoesNotEchoThePassword() throws Exception {
        // Thiếu ngoặc kép quanh mật khẩu: thông báo mặc định của Jackson sẽ chứa nguyên "matkhau123".
        ResultActions result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"a@b.vn\",\"password\": matkhau123}"))
                .andExpect(status().isBadRequest());

        String body = bodyOf(result);
        assertThat(JsonPath.<String>read(body, "$.detail")).isEqualTo("Nội dung yêu cầu không hợp lệ");
        assertThat(body).doesNotContain("matkhau123");
    }

    private String unauthorizedBody(ResultActions result) throws Exception {
        return bodyOf(result.andExpect(status().isUnauthorized()));
    }
}
