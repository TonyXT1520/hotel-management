package vn.toan.hotel.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserRolesTest {
    private final CurrentUser currentUser = new CurrentUser();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static void login(Jwt.Builder builder) {
        Jwt jwt = builder.header("alg", "HS256").subject("42").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @Test
    void readsRolesFromToken() {
        login(Jwt.withTokenValue("t").claim("roles", List.of("OWNER", "MANAGER")));

        assertThat(currentUser.roles()).containsExactly("OWNER", "MANAGER");
    }

    @Test
    void returnsEmptyListWhenTokenHasNoRolesClaim() {
        login(Jwt.withTokenValue("t").claim("hotel_id", 7L));

        assertThat(currentUser.roles()).isEmpty();
    }

    @Test
    void throwsWhenNotLoggedIn() {
        assertThatThrownBy(currentUser::roles).isInstanceOf(IllegalStateException.class);
    }
}
