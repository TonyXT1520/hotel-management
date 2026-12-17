package vn.toan.hotel.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class CurrentUserTest {
    private final CurrentUser currentUser = new CurrentUser();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void readsHotelIdAndUserIdFromToken() {
        Jwt jwt = Jwt.withTokenValue("token-gia")
            .header("alg", "HS256")
            .subject("42")
            .claim("hotel_id", 7L)
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThat(currentUser.hotelId()).isEqualTo(7L);
        assertThat(currentUser.userId()).isEqualTo(42L);
    }

    @Test
    void throwsWhenNotLoggedIn() {
        assertThatThrownBy(currentUser::hotelId).isInstanceOf(IllegalStateException.class);
    }
}
