package vn.toan.hotel.common.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import org.springframework.security.access.AccessDeniedException;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    private static final Pattern UNIQUE_KEY_PATTERN =
        Pattern.compile("for key '([^']+)'");

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {

        log.debug("Resource not found: {}", ex.getResource());

        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Không tìm thấy " + ex.getResource().toLowerCase());
    }

    private ProblemDetail internalError(Exception ex) {

        String errorId = UUID.randomUUID().toString();

        log.error("Unexpected error, errorId={}", errorId, ex);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau."
        );

        problem.setProperty("errorId", errorId);

        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        return internalError(ex);
    }

    public record FieldErrorItem(String field, String message) {}

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
        MethodArgumentNotValidException ex,
        HttpHeaders headers,
        HttpStatusCode status,
        WebRequest request) {

        List<FieldErrorItem> errors = new ArrayList<>();

        ex.getBindingResult().getFieldErrors()
            .forEach(fe -> errors.add(
                new FieldErrorItem(
                    fe.getField(),
                    fe.getDefaultMessage()
                )
            ));

        ex.getBindingResult().getGlobalErrors()
            .forEach(ge -> errors.add(
                new FieldErrorItem(
                    ge.getObjectName(),
                    ge.getDefaultMessage()
                )
            ));

        ProblemDetail problem = ex.getBody();

        problem.setDetail("Dữ liệu không hợp lệ");
        problem.setProperty("errors", errors);

        return ResponseEntity.status(status)
            .headers(headers)
            .body(problem);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
        HandlerMethodValidationException ex,
        HttpHeaders headers,
        HttpStatusCode status,
        WebRequest request) {

        if (ex.isForReturnValue()) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .headers(headers)
                .body(internalError(ex));
        }

        List<FieldErrorItem> errors = ex
            .getParameterValidationResults()
            .stream()
            .flatMap(result -> result.getResolvableErrors()
                .stream()
                .map(err -> new FieldErrorItem(
                    result.getMethodParameter()
                        .getParameterName(),
                    err.getDefaultMessage())))
            .toList();

        ProblemDetail problem = ex.getBody();

        problem.setDetail("Dữ liệu không hợp lệ");
        problem.setProperty("errors", errors);

        return ResponseEntity.status(status)
            .headers(headers)
            .body(problem);
    }


    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT,
            ex.getMessage()
        );
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT,
            "Dữ liệu đã bị người khác thay đổi, vui lòng tải lại"
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrity(DataIntegrityViolationException ex) {
        Throwable t = ex;

        while (t != null && !(t instanceof SQLException)) {
            t = t.getCause();
        }

        if (t instanceof SQLException sqlEx
            && sqlEx.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {

            logUniqueViolation(sqlEx);

            return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Dữ liệu đã tồn tại"
            );
        }

        return internalError(ex);
    }

    private void logUniqueViolation(SQLException sqlEx) {

        String message = sqlEx.getMessage();

        if (message != null) {

            Matcher matcher = UNIQUE_KEY_PATTERN.matcher(message);

            if (matcher.find()) {

                String constraint = matcher.group(1);

                if (constraint.matches("[a-zA-Z0-9_.]+")) {
                    log.warn("Unique violation on {}", constraint);
                    return;
                }
            }
        }

        log.warn(
            "Unique violation: errorCode={}, SQLState={}",
            sqlEx.getErrorCode(),
            sqlEx.getSQLState()
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {

        log.warn("Access denied: {}", ex.getMessage());

        return ProblemDetail.forStatusAndDetail(
            HttpStatus.FORBIDDEN,
            "Bạn không có quyền thực hiện thao tác này"
        );
    }
}

