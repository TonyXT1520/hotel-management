package vn.toan.hotel.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CurrentUser {
    public long hotelId() {
        Number hotelId = jwt().getClaim("hotel_id");
        return hotelId.longValue();
    }

    public long userId() {
        return Long.parseLong(jwt().getSubject());
    }

    /** Vai trò trong token (OWNER, MANAGER, ...); rỗng nếu token không có claim roles. */
    public List<String> roles() {
        List<String> roles = jwt().getClaimAsStringList("roles");
        return roles == null ? List.of() : List.copyOf(roles);
    }

    private Jwt jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwtAuth)) {
            throw new IllegalStateException("Chưa đăng nhập bằng JWT");
        }
        return jwtAuth.getToken();
    }
}
