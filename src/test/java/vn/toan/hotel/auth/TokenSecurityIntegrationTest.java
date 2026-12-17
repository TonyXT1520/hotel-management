package vn.toan.hotel.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import vn.toan.hotel.AbstractIntegrationTest;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TokenSecurityIntegrationTest extends AbstractIntegrationTest {

    @Test
    void meWithoutTokenIs401() throws Exception {
        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void meWithGarbageTokenIs401() throws Exception {
        mockMvc.perform(get("/api/me").header("Authorization", "Bearer khong.phai.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithExpiredTokenIs401() throws Exception {
        // Decoder cho lệch giờ 60 giây, nên cho hết hạn cách đây 5 phút.
        Instant now = Instant.now();
        String token = encode(jwtEncoder, now.minus(Duration.ofMinutes(20)), now.minus(Duration.ofMinutes(5)));

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithWrongSignatureIs401() throws Exception {
        byte[] otherKey = "khoa-khac-hoan-toan-dai-tren-32-byte!!".getBytes(StandardCharsets.UTF_8);
        JwtEncoder forger = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(otherKey, "HmacSHA256")));
        Instant now = Instant.now();
        String token = encode(forger, now, now.plus(Duration.ofMinutes(15)));

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithValidTokenReturnsIdsAndRolesFromToken() throws Exception {
        long hotel = createHotel("Khach san A");
        String email = uniqueEmail();
        long user = createUser(hotel, createAccount(email, null, PASSWORD, "ACTIVE"), "ACTIVE",
                "RECEPTIONIST", "HOUSEKEEPING");
        String token = accessToken(email, PASSWORD, null);

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(user))
                .andExpect(jsonPath("$.hotelId").value(hotel))
                .andExpect(jsonPath("$.roles", contains("HOUSEKEEPING", "RECEPTIONIST")));
    }

    private static String encode(JwtEncoder encoder, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("hotel_id", 1L)
                .claim("roles", List.of("OWNER"))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
