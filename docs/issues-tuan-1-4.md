# Issues tuần 1–4

Dán từng mục dưới đây thành một issue trên GitHub (tiêu đề = dòng `###`, phần còn lại = nội dung).
Mỗi issue làm trên nhánh `feature/<số-issue>-<mô-tả>` tách từ `develop`, merge qua pull request.

Cột **Người làm**: *Tự làm* = bạn viết, Claude chỉ review. *Claude Code* = giao cho Claude Code, bạn review từng dòng.

| # | Tuần | Issue | Người làm | Model gợi ý |
|---|---|---|---|---|
| 1 | 1 | Hoàn tất môi trường và repo | Tự làm | — |
| 2 | 1 | Schema V1 | Tự làm | Opus khi nhờ review |
| 3 | 2 | Đăng nhập JWT và phân quyền nhiều vai trò | Claude Code + tự đọc hiểu | Sonnet |
| 4 | 2 | Nhật ký thao tác (audit log) nền tảng | Claude Code | Sonnet |
| 5 | 3 | Xử lý lỗi tập trung và validation | Tự làm | — |
| 6 | 3 | CRUD tầng, loại phòng, phòng | Claude Code | Sonnet |
| 7 | 3 | CRUD bảng giá | Claude Code | Sonnet |
| 8 | 3 | Tài liệu API bằng Swagger | Claude Code | Haiku |
| 9 | 4 | PriceCalculator (TDD) | Tự làm | Opus khi nhờ review |
| 10 | 4 | Bật chặn merge theo coverage | Claude Code | Haiku |

---

### #1 Hoàn tất môi trường và repo

**Labels:** `setup` · **Tuần 1** · **Tự làm**

Hoàn tất môi trường phát triển và quy trình nhánh trước khi viết tính năng.

**Tiêu chí hoàn thành**
- [ ] `docker compose up -d` chạy được MySQL và Redis
- [ ] `mvnw.cmd verify` ra BUILD SUCCESS trên máy
- [ ] Code đã lên GitHub với 3 nhánh `main`, `test`, `develop`
- [ ] `.github/CODEOWNERS` đã điền đúng tên GitHub
- [ ] Branch protection cho cả 3 nhánh: bắt buộc pull request, bắt buộc CI xanh, bắt buộc Code Owners duyệt
- [ ] Mở một pull request thử vào `develop` và thấy CI tự chạy

---

### #2 Schema V1

**Labels:** `database` · **Tuần 1** · **Tự làm** (Claude chỉ review)

Viết `src/main/resources/db/migration/V1__init_schema.sql` theo mục "Thiết kế database" trong `docs/design.md`.

**Tiêu chí hoàn thành**
- [ ] Đủ bảng: hotels, users, roles, user_roles, floors, room_types, rooms, rate_plans, guests, bookings, stays, stay_guests, services, stay_services, invoices, payments, housekeeping_logs, audit_logs (18 bảng)
- [ ] Mọi bảng nghiệp vụ có `hotel_id` và khóa ngoại tới `hotels`
- [ ] Tiền dùng `DECIMAL(15,2)`; thời gian `DATETIME(6)` lưu UTC
- [ ] `rooms` có cột `version` (optimistic locking)
- [ ] `bookings.room_id` cho phép NULL (gán phòng lúc check-in)
- [ ] Index `bookings(room_id, check_out_expected)` (giải thích được vì sao check_out đứng thứ hai)
- [ ] Ràng buộc UNIQUE hợp lý (ví dụ mã phòng trong một khách sạn)
- [ ] `mvnw.cmd verify` xanh
- [ ] Viết vài dòng trong pull request giải thích 2 lựa chọn thiết kế khó nhất

**Câu hỏi tự trả lời trước khi viết:** khóa ngoại nào nên `ON DELETE RESTRICT`, cái nào `CASCADE`? Vì sao?

---

### #3 Đăng nhập JWT và phân quyền nhiều vai trò

**Labels:** `auth` · **Tuần 2** · **Claude Code** (bạn phải giải thích lại được luồng filter)

**Mô tả**
- Đăng nhập bằng email hoặc số điện thoại + mật khẩu, trả access token JWT (15 phút)
- `accounts` (danh tính + mật khẩu) tách khỏi `users` (một người làm ở một khách sạn): một account có thể làm ở nhiều khách sạn, mỗi nơi một `users` với vai trò riêng
- Làm ở nhiều khách sạn thì phải chọn khách sạn khi đăng nhập; mỗi token gắn đúng một `users.id` và một `hotel_id`
- 4 vai trò: OWNER, MANAGER, RECEPTIONIST, HOUSEKEEPING; một user có nhiều vai trò, quyền là hợp các vai trò
- `hotelId` trong request đăng nhập chỉ dùng để chọn nơi làm và luôn được đối chiếu với DB; sau đó `hotel_id` lấy từ token, không bao giờ lấy từ request
- Mật khẩu băm bằng BCrypt

**Tiêu chí hoàn thành**
- [ ] `POST /api/auth/login` (email hoặc SĐT) trả token; mọi lỗi thông tin đăng nhập (sai mật khẩu, không có tài khoản, account hoặc user bị khóa, `hotelId` không phải nơi đang làm) đều trả 401 cùng một thông báo
- [ ] Làm nhiều khách sạn mà không gửi `hotelId` trả 409 kèm danh sách `{ hotelId, hotelName }`, không cấp token
- [ ] Endpoint không có token trả 401; sai vai trò trả 403
- [ ] Test: user có 2 vai trò dùng được endpoint của cả 2 vai trò
- [ ] Không log mật khẩu hay token
- [ ] Bạn tự vẽ (giấy cũng được) luồng request đi qua Spring Security filter chain và dán ảnh vào pull request

---

### #4 Nhật ký thao tác (audit log) nền tảng

**Labels:** `audit` · **Tuần 2** · **Claude Code**

Xem mục "Nhật ký thao tác (audit log)" trong `docs/design.md`.

**Tiêu chí hoàn thành**
- [ ] Annotation `@Auditable` + Spring AOP ghi vào `audit_logs` trong cùng transaction
- [ ] Ghi: actor, vai trò, action, entity, giá trị trước/sau, lý do, IP, thời điểm
- [ ] Số CCCD bị che trong log; không ghi mật khẩu/token
- [ ] Migration mới cấp cho user ứng dụng chỉ quyền INSERT, SELECT trên `audit_logs` (ghi chú cách làm nếu chưa áp dụng được ở local)
- [ ] Test: thao tác lỗi thì không có dòng log; thao tác thành công thì có đúng một dòng

---

### #5 Xử lý lỗi tập trung và validation

**Labels:** `api` · **Tuần 3** · **Tự làm**

**Tiêu chí hoàn thành**
- [ ] `@RestControllerAdvice` trả lỗi cùng một định dạng (dùng `ProblemDetail`)
- [ ] Lỗi validation trả 400 kèm danh sách trường sai
- [ ] Không tìm thấy trả 404; trùng dữ liệu trả 409; lỗi không lường trước trả 500 và không lộ stack trace
- [ ] Test API cho từng loại lỗi

---

### #6 CRUD tầng, loại phòng, phòng

**Labels:** `room` · **Tuần 3** · **Claude Code**

**Tiêu chí hoàn thành**
- [ ] API thêm/sửa/xóa/xem cho floors, room_types, rooms
- [ ] Mọi truy vấn lọc theo `hotel_id` của user đăng nhập
- [ ] Test: user khách sạn A không đọc được dữ liệu khách sạn B (chuyển từ #3, vì #3 chưa có endpoint nghiệp vụ nào để thử)
- [ ] Chỉ OWNER, MANAGER được thêm/sửa/xóa; mọi vai trò được xem
- [ ] API sơ đồ phòng theo tầng: kiểm tra log SQL, không có N+1 query (ghi số query vào pull request)
- [ ] Không xóa được phòng đang có booking (trả 409)
- [ ] Test service và test API

---

### #7 CRUD bảng giá

**Labels:** `pricing` · **Tuần 3** · **Claude Code**

**Tiêu chí hoàn thành**
- [ ] API quản lý `rate_plans` theo loại phòng: HOURLY (giờ đầu, giờ tiếp), OVERNIGHT, DAILY
- [ ] Giá dùng `BigDecimal`, validate không âm
- [ ] Sửa giá ghi audit log (giá cũ → giá mới)
- [ ] Chỉ OWNER, MANAGER được sửa
- [ ] Test

---

### #8 Tài liệu API bằng Swagger

**Labels:** `docs` · **Tuần 3** · **Claude Code**

**Tiêu chí hoàn thành**
- [ ] Thêm springdoc-openapi bản tương thích Spring Boot 4 (kiểm tra bảng tương thích trước khi chọn version)
- [ ] `/swagger-ui.html` mở được trên môi trường dev, tắt trên production
- [ ] Có nút nhập JWT để thử API cần đăng nhập

---

### #9 PriceCalculator (TDD)

**Labels:** `pricing` · **Tuần 4** · **Tự làm** (Claude chỉ review và gợi ý thêm trường hợp)

Viết test trước, code sau.

**Tiêu chí hoàn thành**
- [ ] Liệt kê ít nhất 12 trường hợp trong pull request trước khi code, ví dụ: ở 30 phút, đúng 1 giờ, 1 giờ 1 phút, qua đêm nhận lúc 21:59 và 22:01, qua ngày, nhận sớm, trả muộn, đổi phòng giữa chừng sang loại giá khác
- [ ] `BigDecimal` + `RoundingMode` ghi rõ; không có `double`
- [ ] Không phụ thuộc Spring (class thuần, test chạy dưới 1 giây)
- [ ] Coverage của class này 100% dòng

---

### #10 Bật chặn merge theo coverage

**Labels:** `ci` · **Tuần 4** · **Claude Code**

**Tiêu chí hoàn thành**
- [ ] Bật execution `check` của JaCoCo trong `pom.xml` (đang để comment)
- [ ] Ngưỡng ban đầu thấp hơn coverage hiện tại một chút để không chặn oan; ghi rõ lộ trình tăng lên 80%
- [ ] Loại trừ class không cần đo (ví dụ `HotelApplication`, DTO)
- [ ] CI đỏ khi coverage dưới ngưỡng (thử bằng một pull request mẫu)
