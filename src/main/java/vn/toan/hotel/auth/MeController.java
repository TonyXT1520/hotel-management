package vn.toan.hotel.auth;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.toan.hotel.auth.dto.MeResponse;

import java.util.List;

/** Trả lại những gì có trong token (không query DB). Dùng để kiểm thử. */
@RestController
public class MeController {

    @GetMapping("/api/me")
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        long hotelId = ((Number) jwt.getClaim("hotel_id")).longValue();
        List<String> roles = jwt.getClaimAsStringList("roles");
        return new MeResponse(Long.parseLong(jwt.getSubject()), hotelId, roles == null ? List.of() : roles);
    }
}
