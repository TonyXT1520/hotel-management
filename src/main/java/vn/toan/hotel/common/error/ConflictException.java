package vn.toan.hotel.common.error;

/** Message được trả thẳng cho client: chỉ dùng câu nghiệp vụ, không chứa dữ liệu nội bộ. */
public class ConflictException extends RuntimeException{
    public ConflictException(String message) { super(message); }
}
