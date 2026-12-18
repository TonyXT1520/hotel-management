package vn.toan.hotel.common.audit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Đánh dấu thao tác cần ghi nhật ký (audit_logs) trong CÙNG transaction với thao tác chính.
 *
 * Bắt buộc: method nằm trong @Transactional (không readOnly) và được gọi qua proxy (từ bean khác,
 * không gọi trong cùng class). Thiếu tx thì aspect ném IllegalStateException và KHÔNG chạy nghiệp vụ.
 * Thao tác ném bất kỳ exception nào thì transaction bị đánh dấu rollback và không có dòng log.
 *
 * Các thuộc tính biểu thức là SpEL: tham số method dùng theo tên (#id), kết quả trả về là #result,
 * bean khác là @tenBean. before/entityId chạy TRƯỚC khi sửa; after/reason chạy SAU khi thành công
 * (entityId chứa #result thì cũng chạy sau).
 *
 * before/after nên trả record/Map/DTO, không trả entity JPA. Dữ liệu được làm sạch (che CCCD,
 * bỏ mật khẩu/token) trước khi ghi.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Auditable {

    /** Mã thao tác, vd UPDATE_PRICE, CANCEL_INVOICE, VIEW_GUEST_ID. */
    String action();

    /** Loại đối tượng, vd RATE_PLAN, INVOICE. Rỗng = không ghi. */
    String entityType() default "";

    /** SpEL ra id đối tượng (bắt buộc, vd "#id" hoặc "#result.id"). */
    String entityId();

    /** SpEL ra giá trị TRƯỚC khi sửa, vd "@ratePlanSnapshots.of(#id)". Rỗng = không có (thao tác tạo mới). */
    String before() default "";

    /** SpEL ra giá trị SAU khi sửa. Mặc định là giá trị trả về; rỗng = không có (thao tác xóa/hủy). */
    String after() default "#result";

    /** SpEL ra lý do (vd "#reason"). Rỗng = không có. */
    String reason() default "";
}
