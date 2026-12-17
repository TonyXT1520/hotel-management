package vn.toan.hotel.auth;

import java.util.Locale;

/**
 * Định danh đăng nhập đã chuẩn hóa.
 * Có '@' → email (trim, chữ thường). Còn lại → SĐT (bỏ khoảng trắng, đầu +84 đổi thành 0).
 */
public record LoginIdentifier(boolean email, String value) {

    public static LoginIdentifier parse(String raw) {
        if (raw.indexOf('@') >= 0) {
            return new LoginIdentifier(true, raw.trim().toLowerCase(Locale.ROOT));
        }
        String phone = raw.replaceAll("\\s+", "");
        if (phone.startsWith("+84")) {
            phone = "0" + phone.substring(3);
        }
        return new LoginIdentifier(false, phone);
    }
}
