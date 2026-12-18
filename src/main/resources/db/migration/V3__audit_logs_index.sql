CREATE INDEX idx_audit_logs_hotel_created ON audit_logs (hotel_id, created_at); -- Phục vụ màn hình nhật ký: mới nhất trước, lọc theo ngày

CREATE INDEX idx_audit_logs_hotel_entity_created ON audit_logs (hotel_id, entity_type, entity_id, created_at); -- Phục vụ tranh chấp lịch sử của đối tượng
