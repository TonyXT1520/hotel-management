package vn.toan.hotel.common.audit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.transaction.NoTransactionException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Unit test với mock: những nhánh khó dựng bằng transaction thật. */
class AuditAspectTest {

    /** Chỉ để lấy một instance @Auditable thật. */
    static class Target {
        @Auditable(action = "TEST", entityId = "1")
        void plain() {
        }

        @Auditable(action = "TEST", entityId = "1", before = "@khongTonTai.x()")
        void withBeforeExpression() {
        }
    }

    private final AuditService auditService = mock(AuditService.class);
    private final BeanFactory beanFactory = mock(BeanFactory.class);
    private final AuditAspect aspect = new AuditAspect(auditService, beanFactory);
    private final ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
    private final Target target = new Target();

    @BeforeEach
    void wireJoinPoint() throws Exception {
        wire("plain");
    }

    @AfterEach
    void resetTransactionState() {
        TransactionSynchronizationManager.setActualTransactionActive(false);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
    }

    private void wire(String methodName) throws Exception {
        Method method = Target.class.getDeclaredMethod(methodName);
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(joinPoint.getTarget()).thenReturn(target);
        when(joinPoint.getArgs()).thenReturn(new Object[0]);
    }

    private Auditable auditable(String methodName) throws Exception {
        return Target.class.getDeclaredMethod(methodName).getAnnotation(Auditable.class);
    }

    @Test
    void rejectsWithoutTransactionBeforeAnythingElse() throws Throwable {
        wire("withBeforeExpression");

        // before = "@khongTonTai.x()" sẽ ném lỗi khác nếu bị đánh giá: thông báo đúng chứng minh check tx đi trước.
        assertThatThrownBy(() -> aspect.audit(joinPoint, auditable("withBeforeExpression")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("@Auditable bắt buộc chạy trong @Transactional");

        verify(joinPoint, never()).proceed();
        verifyNoInteractions(auditService, beanFactory);
    }

    @Test
    void rejectsReadOnlyBeforeEvaluatingExpressions() throws Throwable {
        wire("withBeforeExpression");
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(true);

        assertThatThrownBy(() -> aspect.audit(joinPoint, auditable("withBeforeExpression")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("@Auditable không dùng với readOnly");

        verify(joinPoint, never()).proceed();
        verifyNoInteractions(auditService, beanFactory);
    }

    @Test
    void originalExceptionIsRethrownWithSuppressedWhenSetRollbackOnlyItselfFails() throws Throwable {
        // Giả lập "có tx" ở mức TransactionSynchronizationManager nhưng không có TransactionInterceptor đứng sau:
        // currentTransactionStatus() ném NoTransactionException = setRollbackOnly tự lỗi.
        TransactionSynchronizationManager.setActualTransactionActive(true);
        IOException original = new IOException("loi nghiep vu");
        when(joinPoint.proceed()).thenThrow(original);

        assertThatThrownBy(() -> aspect.audit(joinPoint, auditable("plain")))
                .isSameAs(original);

        assertThat(original.getSuppressed()).hasSize(1);
        assertThat(original.getSuppressed()[0]).isInstanceOf(NoTransactionException.class);
        verifyNoInteractions(auditService);
    }
}
