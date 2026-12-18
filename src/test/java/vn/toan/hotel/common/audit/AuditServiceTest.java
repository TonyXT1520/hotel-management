package vn.toan.hotel.common.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.context.request.RequestContextHolder;
import tools.jackson.databind.json.JsonMapper;
import vn.toan.hotel.auth.CurrentUser;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test: không Spring, không DB. @Transactional(MANDATORY) được kiểm ở AuditServiceIntegrationTest. */
class AuditServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-18T06:00:00Z");

    private final AuditLogRepository repository = mock(AuditLogRepository.class);
    private final CurrentUser currentUser = mock(CurrentUser.class);
    private final AuditService service = new AuditService(
            repository,
            new AuditSanitizer(JsonMapper.builder().build()),
            currentUser,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void withoutHttpRequestIpIsNullButTheRowIsStillWritten() {
        RequestContextHolder.resetRequestAttributes();
        when(currentUser.hotelId()).thenReturn(7L);
        when(currentUser.userId()).thenReturn(42L);
        when(currentUser.roles()).thenReturn(List.of("OWNER", "MANAGER"));

        service.record(new AuditEntry("CLOSE_SHIFT", "SHIFT", 5L, null, null, null));

        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(repository).save(saved.capture());
        AuditLog log = saved.getValue();
        assertThat(log.getIp()).isNull();
        assertThat(log.getHotelId()).isEqualTo(7L);
        assertThat(log.getActorId()).isEqualTo(42L);
        assertThat(log.getActorRoles()).isEqualTo("MANAGER,OWNER");
        assertThat(log.getAction()).isEqualTo("CLOSE_SHIFT");
        assertThat(log.getEntityId()).isEqualTo(5L);
        assertThat(log.getCreatedAt()).isEqualTo(NOW);
    }
}
