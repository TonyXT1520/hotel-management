package vn.toan.hotel.common.audit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.Ordered;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.core.annotation.Order;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.stereotype.Component;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.lang.reflect.Method;

/**
 * Ghi nhật ký cho method @Auditable, chạy BÊN TRONG transaction (xem AuditConfig về thứ tự advisor).
 */
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 50)
public class AuditAspect {

    private static final String RESULT_VARIABLE = "result";

    private final AuditService auditService;
    private final BeanFactory beanFactory;
    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer parameterNames = new DefaultParameterNameDiscoverer();

    public AuditAspect(AuditService auditService, BeanFactory beanFactory) {
        this.auditService = auditService;
        this.beanFactory = beanFactory;
    }

    @Around("@annotation(auditable)")
    public Object audit(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        // 1. Việc ĐẦU TIÊN, trước mọi biểu thức và trước nghiệp vụ.
        // Không có tx thì repository.save() tự commit, record() lỗi sau đó không rollback được:
        // dữ liệu đổi mà không có log. Nên từ chối và KHÔNG chạy nghiệp vụ.
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("@Auditable bắt buộc chạy trong @Transactional");
        }
        if (TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalStateException("@Auditable không dùng với readOnly");
        }

        try {
            // 2. Giá trị TRƯỚC khi sửa (và id nếu chỉ phụ thuộc tham số).
            EvaluationContext context = newContext(joinPoint);
            Object before = evaluate(auditable.before(), context);
            Object entityId = dependsOnResult(auditable.entityId()) ? null : evaluate(auditable.entityId(), context);

            // 3. Nghiệp vụ.
            Object result = joinPoint.proceed();

            // 4. Giá trị SAU khi sửa, rồi ghi log trong cùng transaction.
            context.setVariable(RESULT_VARIABLE, result);
            if (entityId == null) {
                entityId = evaluate(auditable.entityId(), context);
            }
            auditService.record(new AuditEntry(
                    auditable.action(),
                    auditable.entityType().isEmpty() ? null : auditable.entityType(),
                    toLong(entityId, auditable),
                    before,
                    evaluate(auditable.after(), context),
                    asText(evaluate(auditable.reason(), context))));
            return result;
        } catch (Throwable failure) {
            // Không dựa vào rollbackFor: checked exception cũng phải rollback.
            markRollbackOnly(failure);
            throw failure;
        }
    }

    private static void markRollbackOnly(Throwable original) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            return;
        }
        try {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (RuntimeException secondary) {
            // Không để lỗi phụ che mất exception gốc.
            original.addSuppressed(secondary);
        }
    }

    private EvaluationContext newContext(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Object target = joinPoint.getTarget();
        Method method = target == null
                ? signature.getMethod()
                : AopUtils.getMostSpecificMethod(signature.getMethod(), target.getClass());
        MethodBasedEvaluationContext context =
                new MethodBasedEvaluationContext(target, method, joinPoint.getArgs(), parameterNames);
        context.setBeanResolver(new BeanFactoryResolver(beanFactory));
        return context;
    }

    private Object evaluate(String expression, EvaluationContext context) {
        if (expression == null || expression.isBlank()) {
            return null;
        }
        return parser.parseExpression(expression).getValue(context);
    }

    private static boolean dependsOnResult(String expression) {
        return expression.contains("#" + RESULT_VARIABLE);
    }

    private static Long toLong(Object value, Auditable auditable) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException e) {
                // rơi xuống thông báo lỗi bên dưới
            }
        }
        throw new IllegalStateException("@Auditable(action=" + auditable.action()
                + "): entityId '" + auditable.entityId() + "' không ra số nguyên: " + value);
    }

    private static String asText(Object value) {
        return value == null ? null : value.toString();
    }
}
