# CLAUDE.md — quy ước cho Claude Code trong repo này

## Dự án
Backend API quản lý khách sạn: Java 21, Spring Boot 4, Spring Data JPA, MySQL 8.4, Flyway, Testcontainers.
Package gốc: `vn.toan.hotel`. Tài liệu thiết kế: xem `docs/`.

## Lệnh
- Build + toàn bộ test: `mvn verify` (cần Docker đang chạy cho Testcontainers)
- Chạy DB local: `docker compose up -d`
- Chạy app: `mvn spring-boot:run`

## Cấu trúc package (theo tính năng, không theo tầng)
```
vn.toan.hotel
├── common/        # lỗi chung, audit, tiện ích
├── auth/          # đăng nhập, JWT, phân quyền
├── room/          # tầng, loại phòng, phòng
├── pricing/       # bảng giá, PriceCalculator
├── booking/       # đặt phòng, check-in/out, gia hạn
└── billing/       # dịch vụ, hóa đơn
```
Mỗi package tính năng có: `*Controller`, `*Service`, `*Repository`, `dto/`, `domain/`.

## Quy tắc bắt buộc
1. **Mỗi thay đổi phải kèm test.** Logic mới không có test thì chưa xong.
2. **Không sửa hoặc xóa test cũ để CI xanh.** Nếu test cũ đỏ, code mới đang sai. Chỉ sửa test cũ khi issue ghi rõ nghiệp vụ đã đổi.
3. **Không sửa migration Flyway đã có.** Thay đổi schema = file mới `V{n}__mo_ta.sql`.
4. **Tiền dùng `BigDecimal`**, không dùng `double`/`float`. Làm tròn ghi rõ `RoundingMode`.
5. **Thời gian lưu UTC** (`Instant` / `OffsetDateTime`), chỉ đổi múi giờ ở tầng hiển thị.
6. **Mọi query nghiệp vụ lọc theo `hotel_id` lấy từ user đang đăng nhập**, không lấy từ request.
7. **Thao tác nhạy cảm ghi audit log** (giảm giá, hủy hóa đơn, sửa giá, xem CCCD).
8. Không đưa secret, mật khẩu, dữ liệu khách thật vào code, test hay log. Số CCCD trong log phải che.
9. Không thêm dependency mới nếu issue không yêu cầu; nếu cần, giải thích trong pull request.
10. Làm việc trên nhánh `feature/<so-issue>-<mo-ta>`, không commit thẳng vào `develop`, `test`, `main`.
11. Method `@Auditable` (và `@Transactional`) chỉ được gọi từ bean khác, không gọi qua `this` trong cùng class: proxy bị bỏ qua nên không có audit log. `@Auditable` bắt buộc đi cùng `@Transactional` (không readOnly), thiếu thì aspect ném lỗi.

## Phần chủ dự án tự làm (Claude chỉ review, không viết thay)
- Thiết kế schema và index (migration V1)
- `PriceCalculator` và test của nó
- Khóa dữ liệu chống đặt phòng trùng
- Query báo cáo và tối ưu bằng `EXPLAIN`

## Tiết kiệm token
- Chỉ đọc file cần cho việc đang làm; không quét toàn bộ repo khi không được yêu cầu.
- Khi đang sửa, chạy test có chọn lọc: `mvn -q test -Dtest=<TenTest>`. Chỉ chạy `mvn verify` đầy đủ trước khi mở pull request.
- Chạy Maven với `-q`; khi build lỗi chỉ đọc phần lỗi, không in lại cả log.
- Trả lời ngắn: nói đã làm gì và còn gì, không nhắc lại nội dung file.
- Gặp lỗi đã thử sửa 2 lần không được: dừng lại, tóm tắt nguyên nhân nghi ngờ và hỏi, không thử mò tiếp.

## Khi review code
Kiểm tra lần lượt: test cũ có bị sửa không → test mới có bao phủ trường hợp biên không → transaction và lock → phân quyền theo `hotel_id` → audit log → N+1 query.
