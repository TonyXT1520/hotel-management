package vn.toan.hotel.common.audit;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.toan.hotel.auth.CurrentUser;

/** CHỈ nằm trong src/test: đi từ HTTP + JWT thật tới @Auditable để kiểm tra actor, hotel, vai trò, IP. */
@RestController
@RequestMapping("/api/test/audit")
public class AuditProbeController {

    private final AuditProbeService service;
    private final CurrentUser currentUser;

    public AuditProbeController(AuditProbeService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    /** Đổi tên khách sạn của chính người đăng nhập (hotel_id lấy từ JWT, không từ request). */
    @PostMapping("/rename")
    public void rename(@RequestParam String name, @RequestParam(required = false) String reason) {
        service.renameHotel(currentUser.hotelId(), name, reason);
    }
}
