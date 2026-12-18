package vn.toan.hotel.common.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import vn.toan.hotel.auth.CurrentUser;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class AuditService {

    static final int MAX_REASON_LENGTH = 200;

    private final AuditLogRepository repository;
    private final AuditSanitizer sanitizer;
    private final CurrentUser currentUser;
    private final Clock clock;

    public AuditService(AuditLogRepository repository, AuditSanitizer sanitizer, CurrentUser currentUser, Clock clock) {
        this.repository = repository;
        this.sanitizer = sanitizer;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /**
     * Ghi một dòng nhật ký. MANDATORY: bắt buộc nằm trong transaction của thao tác chính,
     * để thao tác thành công thì chắc chắn có log, ghi log lỗi thì thao tác cũng rollback.
     * Gọi ngoài transaction thì ném IllegalTransactionStateException.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditEntry entry) {
        Objects.requireNonNull(entry.action(), "action bắt buộc");
        Objects.requireNonNull(entry.entityId(), "entityId bắt buộc (audit_logs.entity_id NOT NULL)");

        List<String> roles = new ArrayList<>(currentUser.roles());
        roles.sort(String::compareTo);

        AuditLog log = new AuditLog(
                currentUser.hotelId(),
                currentUser.userId(),
                String.join(",", roles),
                entry.action(),
                entry.entityType(),
                entry.entityId(),
                sanitizer.toSanitizedJson(entry.before()),
                sanitizer.toSanitizedJson(entry.after()),
                limitReason(sanitizer.sanitizeText(entry.reason())),
                currentIp(),
                Instant.now(clock));
        repository.save(log);
    }

    private static String limitReason(String reason) {
        if (reason == null || reason.length() <= MAX_REASON_LENGTH) {
            return reason;
        }
        return reason.substring(0, MAX_REASON_LENGTH);
    }

    private static String currentIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            return request.getRemoteAddr();
        }
        return null;
    }
}
