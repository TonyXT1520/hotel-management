package vn.toan.hotel.auth;

/** Mọi lý do đăng nhập thất bại dùng chung một lớp này, không mang lý do cụ thể. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid credentials", null, false, false);
    }
}
