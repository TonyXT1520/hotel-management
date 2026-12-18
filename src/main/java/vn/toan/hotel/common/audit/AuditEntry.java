package vn.toan.hotel.common.audit;

/**
 * Nội dung một dòng nhật ký, chưa làm sạch. before/after là snapshot (record/Map/DTO, không phải entity);
 * AuditService làm sạch (che CCCD, bỏ mật khẩu/token) trước khi ghi. actor, hotel, vai trò, IP do AuditService tự lấy.
 */
public record AuditEntry(String action, String entityType, Long entityId, Object before, Object after, String reason) {
}
