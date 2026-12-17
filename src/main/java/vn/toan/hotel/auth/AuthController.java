package vn.toan.hotel.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.toan.hotel.auth.dto.LoginRequest;
import vn.toan.hotel.auth.dto.LoginResponse;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    static final String INVALID_CREDENTIALS = "Thông tin đăng nhập không đúng";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ResponseEntity<ProblemDetail> invalidCredentials() {
        return problem(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
    }

    @ExceptionHandler(HotelSelectionRequiredException.class)
    ResponseEntity<ProblemDetail> hotelSelectionRequired(HotelSelectionRequiredException ex) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Vui lòng chọn khách sạn");
        body.setProperty("hotels", ex.getHotels());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /**
     * JSON hỏng: thông báo của Jackson có thể chứa nguyên đoạn mật khẩu người dùng gõ.
     * Cố ý KHÔNG dùng và KHÔNG log ex (kể cả message lẫn stack trace).
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemDetail> unreadableBody() {
        return problem(HttpStatus.BAD_REQUEST, "Nội dung yêu cầu không hợp lệ");
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
