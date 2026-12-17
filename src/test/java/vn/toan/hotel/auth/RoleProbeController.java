package vn.toan.hotel.auth;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CHỈ nằm trong src/test: endpoint giả để kiểm thử phân quyền theo vai trò.
 * Component scan của @SpringBootTest tự nạp; không có trong bản build chạy thật.
 */
@RestController
@RequestMapping("/api/test")
public class RoleProbeController {

    @GetMapping("/owner")
    @PreAuthorize("hasRole('OWNER')")
    public String ownerOnly() {
        return "owner";
    }

    @GetMapping("/receptionist")
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public String receptionistOnly() {
        return "receptionist";
    }
}
