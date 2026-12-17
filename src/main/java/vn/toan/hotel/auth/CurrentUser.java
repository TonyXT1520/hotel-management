package vn.toan.hotel.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {
    public long hotelId() {
        Number hotelId = jwt().getClaim("hotel_id");
        return hotelId.longValue();
    }

    public long userId() {
        return Long.parseLong(jwt().getSubject());
    }

    private Jwt jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwtAuth)) {
            throw new IllegalStateException("Chưa đăng nhập bằng JWT");
        }
        return jwtAuth.getToken();
    }
}
