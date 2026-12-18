-- =====================================================================
-- audit_logs: user ứng dụng chỉ được INSERT và SELECT (issue #4)
--
-- KHÔNG chạy bằng Flyway và KHÔNG áp dụng ở local / Testcontainers:
--   local và test dùng MỘT user quyền cao, test còn cần DELETE để dọn dữ liệu.
--
-- Sẽ áp dụng khi dựng server (tuần 9). Lúc đó tách 2 user database:
--   1. User chạy migration: có quyền DDL (CREATE, ALTER, DROP, INDEX, REFERENCES...)
--      trên schema `hotel`. Chỉ dùng khi chạy Flyway lúc deploy.
--   2. User của ứng dụng: chỉ DML (SELECT, INSERT, UPDATE, DELETE) trên các bảng
--      nghiệp vụ; RIÊNG audit_logs chỉ INSERT và SELECT.
--
-- Tên user và mật khẩu lấy từ biến môi trường / secret manager của từng môi trường.
-- Không ghi mật khẩu vào file này. Thay <APP_USER>, <HOST> trước khi chạy.
--
-- Vì sao cấp theo từng bảng: MySQL không cho REVOKE mức bảng trừ đi quyền đã cấp
-- mức schema (hotel.*). Nên KHÔNG cấp hotel.*; liệt kê từng bảng dưới đây.
-- Có bảng mới (migration mới) thì thêm một dòng GRANT cho bảng đó.
-- =====================================================================

-- Bảng nghiệp vụ: DML đầy đủ (theo V1, V2).
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.hotels            TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.accounts          TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.users             TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.roles             TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.user_roles        TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.floors            TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.room_types        TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.rooms             TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.rate_plans        TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.guests            TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.services          TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.bookings          TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.stays             TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.stay_guests       TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.stay_services     TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.invoices          TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.payments          TO '<APP_USER>'@'<HOST>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel.housekeeping_logs TO '<APP_USER>'@'<HOST>';

-- Nhật ký thao tác: chỉ thêm và đọc, không ai sửa/xóa được qua ứng dụng.
GRANT SELECT, INSERT ON hotel.audit_logs TO '<APP_USER>'@'<HOST>';

-- Kiểm tra sau khi áp dụng:
--   SHOW GRANTS FOR '<APP_USER>'@'<HOST>';
--   Đăng nhập bằng user ứng dụng, thử UPDATE / DELETE trên audit_logs:
--   phải bị từ chối (ERROR 1142 ... command denied).
