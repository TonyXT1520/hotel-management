# Hotel management system - project design

Bản xuất từ tài liệu thiết kế ngày 16/12/2026. Bản gốc: https://claude.ai/artifact/GbZwKdXgXPgQjs4SLKWooJ

## Tính năng

Dự án mô phỏng [SHOTEL](https://apps.apple.com/vn/app/shotel-qu%E1%BA%A3n-l%C3%BD-kh%C3%A1ch-s%E1%BA%A1n/id1444842070?l=vi): ứng dụng cho chủ và nhân viên nhà nghỉ, khách sạn nhỏ quản lý tình trạng phòng, nhận/trả phòng, dịch vụ, kho và thu chi. Làm MVP trước cho chạy được trên production, rồi mở rộng sau.

| Module | MVP (giai đoạn 1) | Giai đoạn 2 trở đi |
| --- | --- | --- |
| Tài khoản & phân quyền | Đăng nhập JWT; 4 vai trò: chủ, quản lý, lễ tân, buồng phòng; một nhân viên giữ được nhiều vai trò; nhật ký mọi thao tác (audit log) | Nhiều cơ sở (chuỗi) |
| Phòng | Loại phòng, sơ đồ phòng theo tầng, trạng thái: trống / có khách / đã đặt / chưa dọn | Trạng thái cập nhật real-time (WebSocket) |
| Bảng giá | Giá theo giờ, qua đêm, theo ngày | Giá cuối tuần, ngày lễ, phụ thu nhận sớm/trả muộn |
| Đặt phòng | Tạo, sửa, hủy đặt phòng; chặn đặt trùng | Đặt theo đoàn, đặt cọc, đồng bộ với Booking/Agoda |
| Nhận / đổi / trả phòng | Check-in kèm thông tin khách, đổi phòng, check-out tính tiền | Quét CCCD, xuất hóa đơn PDF, gửi email |
| Dịch vụ & minibar | Menu dịch vụ, thêm dịch vụ vào phòng đang ở | — |
| Dọn phòng | Đánh dấu phòng cần dọn và đã dọn xong | Giao việc cho nhân viên buồng phòng |
| Kho | — | Nhập/xuất kho, cảnh báo sắp hết hàng |
| Thu chi & báo cáo | Doanh thu theo ngày/tháng | Thu chi, giao ca, xuất báo cáo Excel, biểu đồ thống kê |
| Thông báo | — | Push notification khi có khách sắp đến hoặc phòng quá giờ |

Web dành cho lễ tân và quản lý tại quầy; app điện thoại dành cho chủ xem tình trạng phòng và doanh thu từ xa, làm sau khi API đã ổn định.

## Mở rộng thành nền tảng (giai đoạn 3)

Sau khi bản quản lý nội bộ chạy ổn, sản phẩm trở thành nền tảng nhiều khách sạn: chủ doanh nghiệp tự đăng ký, tự quản lý giá và chính sách, khách hàng tìm và đặt phòng trực tuyến, nền tảng thu phí thuê bao thấp hơn Shotel.

| Module | Ai dùng | Nội dung |
| --- | --- | --- |
| Xác minh doanh nghiệp | Chủ doanh nghiệp, admin nền tảng | Chủ đăng tải giấy phép kinh doanh (ảnh/PDF); admin duyệt hoặc từ chối kèm lý do; chưa được duyệt thì khách sạn không hiển thị với khách và không nhận đặt phòng online |
| Giá và chính sách | Chủ doanh nghiệp | Tự sửa bảng giá theo giờ/đêm/ngày, giá cuối tuần, ngày lễ; chính sách hủy phòng, đặt cọc, giờ nhận/trả phòng, phụ thu; mỗi lần sửa được lưu lịch sử |
| Đặt phòng cho khách | Khách hàng | Web/app tìm khách sạn theo khu vực và ngày, xem phòng trống, đặt phòng, nhận xác nhận qua email; khách sạn xác nhận hoặc từ chối |
| Thanh toán online | Khách hàng | Đặt cọc qua cổng thanh toán (VNPay hoặc MoMo); xử lý hoàn tiền theo chính sách hủy của từng khách sạn |
| Gói thuê bao | Chủ doanh nghiệp | Các gói theo số phòng; dùng thử miễn phí; nhắc gia hạn; khóa tính năng khi hết hạn nhưng không xóa dữ liệu |
| Quản trị nền tảng | Admin nền tảng (bạn) | Duyệt giấy phép, quản lý gói và doanh thu, khóa tài khoản vi phạm, xem nhật ký thao tác |
| Thông báo lưu trú | Chủ doanh nghiệp | Xuất thông tin khách đúng mẫu để khai báo trên cổng của Bộ Công an; tích hợp trực tiếp nếu có API chính thức |

**Pháp lý cần làm đúng ngay từ thiết kế:**

- Dữ liệu khách (họ tên, số CCCD, ảnh giấy tờ) chịu Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15, hiệu lực từ 01/01/2026, và Nghị định 356/2025/NĐ-CP (thay Nghị định 13/2023). Cần: xin đồng ý của khách, mã hóa số CCCD, chỉ thu dữ liệu cần thiết, cho phép xem/sửa/xóa theo yêu cầu.
- Giấy phép kinh doanh và ảnh giấy tờ lưu ở kho riêng tư (S3 private, link tải có hạn), không bao giờ để link công khai.
- Thông báo lưu trú: từ 21/05/2026 Bộ Công an vận hành cổng khai báo chung thay cho phần mềm ASM, ban đầu ở một số tỉnh/thành. Kiểm tra lại phạm vi áp dụng trước khi làm tính năng này.
- Điều khoản sử dụng và chính sách quyền riêng tư: có thể nhờ Claude soạn bản nháp, nhưng phải có luật sư duyệt trước khi thu phí thật.

**Câu hỏi mở:** Shotel không công bố bảng giá công khai; cần hỏi trực tiếp giá của Shotel và 2–3 đối thủ khác trước khi chốt mức phí.

## Kiến trúc

```mermaid
flowchart TB
    guest["Web/app đặt phòng<br/>khách hàng (giai đoạn 3)"]
    web["Web quản lý (React)<br/>chủ, lễ tân, admin"]
    app["App di động (Flutter)<br/>chủ khách sạn"]
    subgraph server["Server · Docker Compose (VPS hoặc AWS EC2)"]
        nginx["Nginx<br/>HTTPS, reverse proxy, blue-green"]
        api["Spring Boot API (Java 21)<br/>Auth · Phòng · Giá · Đặt phòng · Hóa đơn · Báo cáo"]
        mysql[("MySQL 8")]
        redis[("Redis")]
        s3[("Lưu trữ file S3<br/>giai đoạn 3")]
        mon["Prometheus + Grafana"]
    end
    ci["GitHub Actions<br/>test, build image"]
    guest --> nginx
    web --> nginx
    app --> nginx
    nginx --> api
    api --> mysql
    api --> redis
    api --> s3
    mon -- thu metrics --> api
    ci -- deploy qua SSH --> server
```

Một API duy nhất phục vụ cả web và app, nên toàn bộ nghiệp vụ và phân quyền nằm ở backend. Cả hệ thống chạy bằng Docker Compose trên một server, đủ cho dự án cá nhân và dễ chuyển lên Kubernetes sau này.

## Công nghệ

Backend là trọng tâm vì đó là vị trí bạn ứng tuyển; frontend và app chỉ cần đủ dùng.

| Phần | Công nghệ | Lý do chọn |
| --- | --- | --- |
| Backend API | Java 21, Spring Boot 3, Spring Security (JWT), Spring Data JPA, Flyway | Đúng stack Java backend nhà tuyển dụng tìm; Flyway quản lý migration database |
| Database | MySQL 8 | Bạn đã quen; MySQL 8 có recursive CTE và row locking đủ cho bài toán đặt phòng |
| Cache | Redis | Cache sơ đồ phòng, bảng giá; học cache invalidation |
| Web quản lý | React + Vite (hoặc Next.js) | Phổ biến, nhiều tài liệu; dùng AI hỗ trợ nhiều ở phần này |
| App di động | Flutter hoặc React Native | Một codebase cho Android và iOS; làm sau cùng |
| Test | JUnit 5, Mockito, Testcontainers | Test với MySQL thật trong Docker, không dùng database giả |
| Tài liệu API | springdoc-openapi (Swagger UI) | Nhà tuyển dụng mở là thử được API ngay |
| Hạ tầng | Docker, Docker Compose, Nginx, GitHub Actions, VPS hoặc AWS EC2 | Nối tiếp kinh nghiệm bạn đã có, nâng lên mức làm chủ |
| Giám sát | Spring Boot Actuator, Prometheus, Grafana | Có số liệu thật để đưa vào CV |
| Load test | k6 | Đo RPS, độ trễ p95, tỉ lệ lỗi |

## Thiết kế database

Mọi bảng nghiệp vụ đều có `hotel_id` để sau này mở rộng thành chuỗi nhiều cơ sở mà không phải sửa schema; ngoại lệ duy nhất là `accounts` (danh tính đăng nhập, dùng chung cho mọi khách sạn người đó làm việc). Tiền lưu `DECIMAL(15,2)`, tính toán bằng `BigDecimal`.

| Bảng | Cột chính | Ghi chú |
| --- | --- | --- |
| `hotels` | id, name, address, phone, created\_at | Gốc của mọi dữ liệu |
| `accounts` | id, email, phone, password\_hash, status (ACTIVE / LOCKED), created\_at | Danh tính đăng nhập, không có `hotel_id`. UNIQUE (email), UNIQUE (phone); CHECK có ít nhất email hoặc phone. Một account có nhiều `users` (mỗi khách sạn một) |
| `users` | id, hotel\_id, account\_id, full\_name, status (ACTIVE / LOCKED), created\_at | Một người làm ở một khách sạn; không còn username, password\_hash (nằm ở `accounts`). UNIQUE (account\_id, hotel\_id); nghỉ việc ở một nơi thì LOCKED dòng đó, không xóa |
| `roles`, `user_roles` | roles: id, code (OWNER, MANAGER, RECEPTIONIST, HOUSEKEEPING); user\_roles: khóa chính ghép (user\_id, role\_id) | Nhiều-nhiều; users → user\_roles CASCADE, roles → user\_roles RESTRICT |
| `floors` | id, hotel\_id, name, sort\_order | Một tầng có nhiều phòng |
| `room_types` | id, hotel\_id, name, capacity | Đơn, đôi, VIP… |
| `rooms` | id, hotel\_id, floor\_id, room\_type\_id, code, status, version | UNIQUE (hotel\_id, code); `version` cho optimistic locking |
| `rate_plans` | id, hotel\_id, room\_type\_id, kind (HOURLY / OVERNIGHT / DAILY), first\_hour\_price, next\_hour\_price, price, valid\_from, valid\_to | CHECK theo kind: HOURLY dùng giá giờ, còn lại dùng price; valid\_to NULL = không hết hạn |
| `guests` | id, hotel\_id, full\_name, id\_type (CCCD / PASSPORT), id\_number, date\_of\_birth, nationality, phone | Đủ thông tin khai báo lưu trú |
| `bookings` | id, hotel\_id, source (WALK\_IN / PHONE / ONLINE), guest\_id, room\_type\_id, room\_id, check\_in\_expected, check\_out\_expected, status, version, created\_by, created\_at | Mọi lượt chiếm phòng đều có booking, kể cả khách vãng lai, nên kiểm tra phòng trống chỉ ở một bảng. room\_id NULL tới khi gán phòng. CHECK (check\_out\_expected > check\_in\_expected). Trạng thái: BOOKED, CHECKED\_IN, OVERSTAY, CHECKED\_OUT, CANCELLED; hủy bằng trạng thái, không xóa |
| `stays` | id, hotel\_id, booking\_id (NOT NULL), room\_id, rate\_plan\_id, status (IN\_HOUSE / CHECKED\_OUT), actual\_check\_in, actual\_check\_out, version, created\_by | Một booking có nhiều stay khi khách đổi phòng |
| `stay_guests` | khóa chính ghép (stay\_id, guest\_id), is\_primary | Nhiều khách một phòng, đúng một người chính; stays → stay\_guests CASCADE |
| `services` | id, hotel\_id, name, price, unit, active | Ngừng bán thì active = false, không xóa |
| `stay_services` | id, hotel\_id, stay\_id, service\_id, quantity, unit\_price, created\_by, created\_at | unit\_price là giá tại lúc dùng |
| `invoices` | id, hotel\_id, booking\_id, guest\_id (người trả tiền), invoice\_no, status (DRAFT / ISSUED / VOID), room\_amount, service\_amount, discount, total, policy\_snapshot, created\_by, created\_at, issued\_at | Một hóa đơn cho cả booking, gộp mọi stay; UNIQUE (hotel\_id, invoice\_no); đã ISSUED thì chỉ VOID, không sửa |
| `payments` | id, hotel\_id, booking\_id, invoice\_id, kind (DEPOSIT / PAYMENT / REFUND), method (CASH / CARD / TRANSFER), amount, paid\_at, created\_by | Tiền cọc gắn booking, thanh toán gắn hóa đơn; một hóa đơn trả được nhiều lần |
| `housekeeping_logs` | id, hotel\_id, room\_id, status, done\_by, done\_at | Lịch sử dọn phòng; nối rooms và users |
| `audit_logs` | id, hotel\_id, actor\_id, actor\_roles, action, entity\_type, entity\_id, before\_json, after\_json, reason, ip, created\_at | Chỉ thêm, không sửa, không xóa |

**Quy tắc xóa:** mọi khóa ngoại là RESTRICT, trừ users → user\_roles và stays → stay\_guests là CASCADE. Dữ liệu nghiệp vụ không bao giờ xóa cứng: nhân viên chuyển LOCKED, dịch vụ active = false, booking CANCELLED, hóa đơn VOID.

**Nhận khách vãng lai:** lễ tân chọn phòng trống, quét CCCD, chọn cách tính giá, bấm xác nhận. Trong một transaction, hệ thống tạo booking (source WALK\_IN, status CHECKED\_IN), stay, stay\_guests và ghi audit log.

Index quan trọng nhất: `bookings(room_id, check_out_expected)` để kiểm tra phòng trống nhanh. Cột ngày trả phòng đứng thứ hai vì điều kiện check\_out\_expected > ngày bắt đầu loại được gần hết booking đã kết thúc, còn check\_in\_expected < ngày kết thúc thì hầu như booking cũ nào cũng thỏa. Kiểm chứng bằng EXPLAIN khi có dữ liệu.

Bảng thêm cho giai đoạn nền tảng (thiết kế sẵn `hotel_id` ở trên giúp thêm các bảng này không phải sửa bảng cũ):

| Bảng | Cột chính | Ghi chú |
| --- | --- | --- |
| `business_licenses` | id, hotel\_id, license\_number, file\_key, status (PENDING / APPROVED / REJECTED), reject\_reason, reviewed\_by, reviewed\_at | `file_key` trỏ tới file trong S3 private, không lưu URL công khai |
| `hotel_policies` | id, hotel\_id, check\_in\_time, check\_out\_time, cancel\_free\_hours, deposit\_percent, early\_late\_fee\_rule | Một khách sạn một bản chính sách hiện hành |
| `price_change_logs` | id, rate\_plan\_id, old\_value, new\_value, changed\_by, changed\_at | Lịch sử sửa giá và chính sách |
| `customers` | id, email, phone, full\_name, password\_hash | Tài khoản khách đặt phòng, tách khỏi `users` của khách sạn |
| `bookings (thêm cột)` | customer\_id (cho phép NULL), policy\_snapshot | `policy_snapshot` lưu chính sách tại lúc đặt để xử lý hủy/hoàn tiền đúng. Không tạo bảng đặt phòng riêng cho khách online: thêm các cột này vào bookings bằng một migration mới |
| `payments` | Bảng đã có từ V1; giai đoạn 3 thêm provider, provider\_txn\_id, idempotency\_key | `idempotency_key` chống ghi nhận trùng khi cổng thanh toán gọi callback nhiều lần |
| `subscription_plans`, `subscriptions` | plan: name, max\_rooms, monthly\_price; subscription: hotel\_id, plan\_id, start\_date, end\_date, status | Khóa tính năng khi hết hạn, không xóa dữ liệu |
| `audit_logs` | id, hotel\_id, actor\_id, actor\_roles, action, entity\_type, entity\_id, before\_json, after\_json, reason, ip, created\_at | Đã có từ MVP; chi tiết ở mục Nhật ký thao tác |

## Bài toán kỹ thuật cần tự giải

Đây là phần làm nên giá trị của dự án: mỗi bài toán khớp với một câu bạn chưa trả lời được trong bài kiểm tra. Tự giải trước, chỉ hỏi AI để review.

| Bài toán | Tình huống | Cách giải cần học | Câu kiểm tra liên quan |
| --- | --- | --- | --- |
| Đặt phòng trùng | Hai lễ tân đặt cùng một phòng cùng lúc | Transaction + `SELECT ... FOR UPDATE` (pessimistic lock), hoặc cột `version` (optimistic lock); viết test chạy 2 thread song song để chứng minh | Câu 1 (`@Transactional`) |
| Tính tiền phòng | Giờ đầu, giờ tiếp theo, qua đêm, ngày; nhận sớm, trả muộn | `BigDecimal` + `RoundingMode`; tách thành class `PriceCalculator` có unit test cho từng trường hợp | Câu 4 (kiểu dữ liệu tiền) |
| N+1 query | Màn hình sơ đồ phòng tải 50 phòng kèm loại phòng và booking hiện tại | Bật log SQL, đếm số query, sửa bằng `JOIN FETCH` hoặc `@EntityGraph`, đo lại | Câu 2 (N+1) |
| Phân quyền | Lễ tân không được xóa hóa đơn; người của khách sạn A không xem được dữ liệu khách sạn B | Spring Security + `@PreAuthorize`; mọi query lọc theo `hotel_id` lấy từ token, không lấy từ request | Câu 3 (phân quyền) |
| Index | Tìm phòng trống trong khoảng ngày | Composite index, đọc `EXPLAIN` trước và sau khi thêm index | Câu 5 (index) |
| Hóa đơn không đổi | Giá dịch vụ thay đổi sau khi khách đã dùng | Lưu `unit_price` lúc bán; hóa đơn đã chốt thì chỉ được hủy và tạo lại, không sửa | — |
| Cache | Sơ đồ phòng đọc rất nhiều, ghi ít | Redis cache, xóa cache khi trạng thái phòng thay đổi | — |

## Khách đang ở muốn gia hạn khi phòng đã có người đặt

Nguyên tắc: đặt phòng đã xác nhận được ưu tiên, nhưng hệ thống phải phát hiện xung đột sớm và tự đưa ra phương án, để lễ tân chỉ cần chọn chứ không phải tự tra cứu.

**Thiết kế để xung đột ít xảy ra:**

- Đặt phòng online và đặt trước giữ **loại phòng**, không giữ số phòng cụ thể; số phòng được gán lúc khách đến (cột `room_id` của booking để trống cho tới khi check-in). Nhờ vậy khách đang ở phòng 101 có thể ở tiếp, khách mới được gán phòng khác cùng loại.
- Gia hạn là một lần sửa booking, đi qua đúng hàm kiểm tra phòng trống và khóa dữ liệu như khi đặt mới, nên hai người không thể cùng chiếm một phòng.
- Giờ trả phòng, phụ thu quá giờ và quyền ưu tiên của khách đã đặt được ghi trong chính sách, hiện cho khách lúc check-in, khách xác nhận một lần.

**Hệ thống tự cảnh báo trước:** sáng mỗi ngày (giờ do chủ cấu hình), màn hình lễ tân hiện danh sách phòng phải trả đúng giờ vì có khách đến. Có thể gửi tin nhắn hỏi khách đang ở có muốn gia hạn không, để biết sớm thay vì sát giờ trả phòng.

**Khi khách yêu cầu gia hạn, hệ thống tự xét theo thứ tự:**

1. Phòng hiện tại trống trong thời gian gia hạn → gia hạn ngay, tự tính thêm tiền theo bảng giá.
2. Phòng có người đặt nhưng khách sắp đến chưa được gán phòng, và còn phòng cùng loại trống → gán khách sắp đến sang phòng khác; khách đang ở ở tiếp, không ai phải dọn đồ.
3. Còn phòng khác cùng loại (hoặc loại tốt hơn) → đề xuất khách đang ở đổi phòng để gia hạn; hệ thống ghi nhận đổi phòng, giá tính tiếp liền mạch.
4. Hết phòng → áp dụng chính sách: khách đang ở trả phòng đúng giờ; nếu không trả, phòng tự chuyển trạng thái "quá giờ" và phụ thu tự cộng theo bảng giá. Đồng thời hệ thống gợi ý phòng loại cao hơn để nâng hạng miễn phí cho khách sắp đến.

Trường hợp hiếm: hết hoàn toàn phòng phù hợp khi khách đã đặt tới nơi → hệ thống hiện thông tin để lễ tân liên hệ khách sạn đối tác và ghi lý do; trường hợp này cần được chủ khách sạn quyết định chính sách từ trước.

Bài toán kỹ thuật đi kèm: máy trạng thái của booking (BOOKED → CHECKED\_IN → OVERSTAY → CHECKED\_OUT), job định kỳ phát hiện quá giờ, và test đồng thời cho thao tác gia hạn.

## Giảm việc cho nhân viên trực

Mỗi tính năng phải làm lễ tân bớt thao tác so với sổ sách hoặc phần mềm cũ; tính năng nào làm tăng việc thì không đưa vào. Mục tiêu đo được: check-in dưới 1 phút, check-out dưới 30 giây, không gõ lại một thông tin hai lần.

| Công việc | Cách làm thủ công | Trên hệ thống |
| --- | --- | --- |
| Nhập thông tin khách | Chép tay hoặc gõ từ CCCD | Quét mã QR trên CCCD bằng camera điện thoại hoặc máy quét, tự điền họ tên, số CCCD, ngày sinh, địa chỉ; khách đặt online đã tự điền trước |
| Chọn phòng | Nhìn sổ, hỏi đồng nghiệp | Hệ thống gợi ý sẵn phòng phù hợp (đã dọn, đúng loại); lễ tân bấm chọn |
| Tính tiền | Tự cộng giờ, đêm, phụ thu, dịch vụ | Tự tính khi bấm trả phòng; lễ tân chỉ xem tổng và xác nhận |
| Thu tiền chuyển khoản | Khách chuyển, lễ tân mở app ngân hàng dò | Hiện mã VietQR đúng số tiền và nội dung; khi có tích hợp thông báo giao dịch từ ngân hàng thì tự đánh dấu đã thu |
| Báo dọn phòng | Gọi hoặc nhắn cho buồng phòng | Trả phòng xong, phòng tự chuyển "cần dọn" và báo lên điện thoại nhân viên buồng phòng; dọn xong bấm một nút |
| Khai báo lưu trú | Gõ lại thông tin khách lên cổng của công an | Xuất sẵn dữ liệu đúng mẫu từ lúc check-in, không gõ lại |
| Giao ca | Đếm tiền, ghi sổ, nhắn tin | Báo cáo giao ca tự tạo: tiền mặt, chuyển khoản, phòng đang có khách, việc tồn |
| Nhớ việc trong ngày | Ghi giấy, nhớ trong đầu | Màn hình "Hôm nay": khách sắp đến, phòng sắp trả, phòng quá giờ, phòng cần dọn |

Cách đảm bảo: trước khi làm mỗi màn hình, viết ra số bước hiện tại và số bước mục tiêu; sau khi làm, nhờ một lễ tân thật dùng thử và bấm giờ. Mặc định mọi trường hợp phổ biến nhất (giá theo loại phòng, giờ trả phòng chuẩn) để lễ tân chỉ sửa khi khác thường.

## Vai trò nhân viên và nhắc việc theo công đoạn

Một nhân viên có thể giữ nhiều vai trò cùng lúc, ví dụ người trực đêm ở nhà nghỉ nhỏ vừa là lễ tân vừa dọn phòng. Quyền của nhân viên là hợp các quyền của mọi vai trò họ giữ, và màn hình hiện đủ các mục của những vai trò đó. Nhắc việc chỉ gửi cho người **đang trong ca** và có vai trò phù hợp; không ai nhận thì chuyển lên quản lý.

| Vai trò | Việc chính | Nhận nhắc việc về |
| --- | --- | --- |
| Chủ (OWNER) | Xem doanh thu, cấu hình giá, chính sách, nhân viên | Thuê bao sắp hết hạn, giấy phép bị từ chối, việc bị chuyển lên mà quản lý chưa xử lý |
| Quản lý (MANAGER) | Duyệt giảm giá, xử lý sự cố, kho | Việc quá hạn của nhân viên, kho sắp hết |
| Lễ tân (RECEPTIONIST) | Đặt phòng, nhận/trả phòng, thu tiền | Khách sắp đến, phòng sắp đến giờ trả, phòng quá giờ, đặt phòng online chờ xác nhận, giao ca |
| Buồng phòng (HOUSEKEEPING) | Dọn phòng, báo hỏng hóc | Phòng cần dọn, phòng cần dọn gấp vì sắp có khách |

Các mốc nhắc việc (thời gian là mặc định, chủ khách sạn chỉnh được):

| Công đoạn | Khi nào nhắc | Gửi cho | Chưa xử lý thì |
| --- | --- | --- | --- |
| Khách đặt trước sắp đến | 60 phút trước giờ đến dự kiến | Lễ tân trong ca | — |
| Phòng phải trả đúng giờ vì có khách đến | Đầu ca sáng và 30 phút trước giờ trả | Lễ tân trong ca | — |
| Phòng quá giờ trả | Ngay khi quá giờ | Lễ tân trong ca | Sau 30 phút báo quản lý |
| Phòng cần dọn | Ngay khi khách trả phòng | Buồng phòng trong ca | Sau 45 phút báo lễ tân |
| Phòng cần dọn gấp | Khi có khách đến trong 2 giờ tới mà phòng chưa sạch | Buồng phòng và lễ tân | Sau 20 phút báo quản lý |
| Đặt phòng online chờ xác nhận | Ngay khi có đặt phòng | Lễ tân trong ca | Sau 15 phút báo quản lý |
| Giao ca | 15 phút trước khi hết ca | Người đang trực | — |
| Kho sắp hết | Khi dưới mức tối thiểu | Quản lý | — |
| Thuê bao sắp hết hạn | 7 ngày và 1 ngày trước | Chủ | — |

Nhắc việc phải giảm việc chứ không làm phiền thêm:

- Chỉ nhắc khi có việc cần làm, mỗi thông báo kèm nút làm ngay ("Đã dọn", "Xác nhận", "Gia hạn").
- Một người bấm nhận việc thì thông báo trên máy người khác tự tắt, tránh hai người cùng làm.
- Việc xong thì nhắc tự hủy; hệ thống không gửi lại nhắc đã gửi.
- Nhân viên nhận nhắc trong app (thời gian thực) và push trên điện thoại; Zalo hoặc Telegram là tùy chọn.

Thiết kế kỹ thuật:

- Sự kiện nghiệp vụ (trả phòng, đặt phòng mới) phát ra domain event; dịch vụ nhắc việc nghe sự kiện và tạo nhắc.
- Một job chạy mỗi phút tìm các mốc theo thời gian (sắp đến, quá giờ, quá hạn chưa xử lý).
- Gửi qua WebSocket cho app đang mở và Firebase Cloud Messaging cho push.
- Bảng mới: `shifts` (user\_id, hotel\_id, start\_at, end\_at), `notification_rules` (hotel\_id, type, lead\_minutes, escalate\_after\_minutes, target\_roles), `notifications` (id, user\_id, type, entity\_type, entity\_id, status, dedup\_key, created\_at, handled\_by, handled\_at). `dedup_key` duy nhất để không gửi trùng.

## Nhật ký thao tác (audit log)

Mọi thao tác thay đổi dữ liệu và mọi lần xem dữ liệu cá nhân của khách đều được ghi lại từ MVP, không đợi tới giai đoạn nền tảng. Nhật ký chỉ được thêm, không ai sửa hay xóa được, kể cả chủ khách sạn, để khi có tranh chấp hoặc thất thoát thì truy ra được ai làm, lúc nào, thay đổi gì.

| Mỗi dòng nhật ký ghi | Ví dụ |
| --- | --- |
| Ai làm | user\_id, tên, vai trò lúc thao tác, ca trực |
| Làm gì | CHECK\_OUT, UPDATE\_PRICE, CANCEL\_INVOICE, VIEW\_GUEST\_ID |
| Trên đối tượng nào | invoice #1024, phòng 101, khách #553 |
| Giá trị trước và sau | giá 300.000 → 250.000; trạng thái PAID → CANCELLED |
| Lý do | Bắt buộc nhập với thao tác nhạy cảm (bảng dưới) |
| Lúc nào, từ đâu | thời điểm, địa chỉ IP, thiết bị (web hay app) |

Thao tác nhạy cảm phải nhập lý do, và chủ hoặc quản lý nhận thông báo ngay:

- Giảm giá hoặc sửa tiền phòng sau khi hệ thống đã tính.
- Hủy hoặc sửa hóa đơn đã chốt.
- Xóa hoặc hủy đặt phòng, check-out mà không thu tiền.
- Sửa bảng giá, chính sách, phân quyền nhân viên.
- Xem hoặc xuất số CCCD, ảnh giấy tờ của khách.

Cảnh báo bất thường tự động gửi chủ khách sạn (ngưỡng chỉnh được): một nhân viên hủy hơn 3 hóa đơn trong ca; phòng chuyển sang "cần dọn" nhưng không có lượt check-out (dấu hiệu cho thuê ngoài sổ); sửa giá ngoài giờ làm việc; đăng nhập từ thiết bị lạ.

Ghi nhật ký sao cho an toàn:

- Không ghi mật khẩu, token; số CCCD chỉ ghi dạng che, giữ 4 số cuối (`********5678`).
- Chỉ chủ và quản lý xem được nhật ký; màn hình lọc theo nhân viên, ngày, loại thao tác, đối tượng.
- Lưu tối thiểu theo thời hạn chủ khách sạn cấu hình (mặc định 2 năm); nhật ký của dữ liệu cá nhân xử lý theo yêu cầu xóa của khách đúng luật.

Thiết kế kỹ thuật:

- Bảng `audit_logs` (id, hotel\_id, actor\_id, actor\_roles, action, entity\_type, entity\_id, before\_json, after\_json, reason, ip, device, created\_at), chia partition theo tháng.
- Ghi trong cùng transaction với thao tác: thao tác thành công thì chắc chắn có log, log lỗi thì thao tác cũng không được lưu.
- Tài khoản database của ứng dụng chỉ có quyền INSERT và SELECT trên bảng này, không có UPDATE và DELETE.
- Dùng annotation tự viết `@Auditable` với Spring AOP cho các service, để không phải chèn code ghi log khắp nơi; Hibernate Envers lưu lịch sử phiên bản cho bảng giá và hóa đơn.
- Tách khỏi log kỹ thuật của ứng dụng (lỗi, hiệu năng), loại này đưa vào Grafana Loki.
- Test: mỗi thao tác nhạy cảm có test kiểm tra đã sinh đúng dòng nhật ký.

## DevOps

Mục tiêu: code đi qua ba môi trường dev → test → production, mỗi bước tự động test, build và deploy, không gián đoạn, người dùng thật dùng thử trước khi lên production, và có số liệu đo được để ghi vào CV.

1. **Docker:** Dockerfile multi-stage cho backend (image dưới 300 MB, chạy user không phải root); `docker-compose.yml` chạy cả backend, MySQL, Redis, Nginx trên máy local bằng một lệnh.
2. **CI với GitHub Actions:** mỗi pull request chạy build, unit test, integration test (Testcontainers); test đỏ thì không merge được.
3. **CD:** merge vào `main` thì deploy lên production đúng image đã chạy thử trên môi trường test (xem mục Nhánh và môi trường bên dưới).
4. **Zero-downtime deploy:** chạy container mới song song container cũ (blue-green), chờ `/actuator/health` trả UP, chuyển Nginx upstream, reload Nginx, tắt container cũ. Migration database theo kiểu expand → migrate → contract.
5. **HTTPS và bảo mật:** Nginx + Let's Encrypt; mật khẩu và secret nằm trong GitHub Secrets và file `.env` trên server, không bao giờ commit lên Git.
6. **Giám sát:** Actuator xuất metrics, Prometheus thu thập, Grafana vẽ dashboard (số request, độ trễ p95, tỉ lệ lỗi, CPU, RAM); cảnh báo qua Telegram khi lỗi tăng.
7. **Load test:** script k6 mô phỏng lễ tân xem sơ đồ phòng và đặt phòng; ghi lại RPS, p95, tỉ lệ lỗi trước và sau khi tối ưu.
8. **Sao lưu:** cron backup MySQL hằng ngày, thử khôi phục ít nhất một lần.

### Nhánh và môi trường

Giữ đúng quy trình ở công ty cũ: xong ở dev thì lên test cho người dùng thử (UAT), người dùng đồng ý mới lên `main`.

| Nhánh | Môi trường | Tự deploy khi | Ai dùng | Dữ liệu |
| --- | --- | --- | --- | --- |
| `feature/*` | Chạy local và CI | Mở pull request | Claude Code, bạn | Giả |
| `develop` | dev.\<tên-miền> | Merge pull request vào `develop` | Bạn tự kiểm tra | Giả, reset được bất cứ lúc nào |
| `test` | test.\<tên-miền> | Merge `develop` vào `test` | Lễ tân, chủ khách sạn dùng thử | Giả nhưng giống thật; không bao giờ dùng dữ liệu khách thật |
| `main` | Production | Merge `test` vào `main`, bạn bấm duyệt | Người dùng thật | Thật, sao lưu hằng ngày |
| `hotfix/*` | — | Tách từ `main` khi cần sửa gấp | Bạn | — |

Nguyên tắc:

- **Build một lần, dùng lại nhiều lần:** image được build một lần khi vào `develop`, gắn tag theo commit, rồi chính image đó được đưa lên test và production. Thứ người dùng đã thử là đúng thứ được phát hành.
- **Mỗi môi trường một database và bộ secret riêng;** migration Flyway chạy trên test trước, nên lỗi migration lộ ra trước khi đụng production.
- **Hotfix** merge vào `main`, sau đó merge ngược về `test` và `develop` để không mất bản sửa.
- **Duyệt production** bằng GitHub Environments có người duyệt bắt buộc (bạn).
- **Chi phí thấp:** lúc đầu dev và test chạy chung một VPS nhỏ bằng hai Docker Compose project, Nginx chia theo tên miền con; production tách ra VPS riêng khi có khách hàng thật.

### Test đi cùng tính năng

Một tính năng chỉ được coi là xong khi có test đi kèm trong cùng pull request. Toàn bộ test cũ chạy lại ở mỗi pull request, nên thay đổi nào làm hỏng tính năng đã duyệt sẽ bị chặn trước khi merge.

| Loại test | Kiểm tra gì | Công cụ | Chạy khi |
| --- | --- | --- | --- |
| Unit | Logic thuần: tính giá, chính sách hủy, trạng thái booking, phân quyền | JUnit 5, Mockito, AssertJ | Mỗi lần build |
| Integration | Transaction, khóa dữ liệu khi đặt phòng, query, migration Flyway trên MySQL thật | Testcontainers | Mỗi pull request |
| API | Mã lỗi, validation, phân quyền từng endpoint, nhật ký thao tác | Spring MockMvc | Mỗi pull request |
| Hồi quy cho lỗi đã sửa | Mỗi lỗi sửa xong có một test tái hiện lỗi đó | JUnit 5 | Mỗi pull request |
| End-to-end | Vài luồng chính: đặt phòng → check-in → gia hạn → check-out | Playwright | Sau khi deploy lên dev và test |

Quy tắc:

- **Điều kiện hoàn thành của mỗi issue:** code, test và CI xanh. Pull request có logic mới mà không có test thì không merge.
- **Viết test trước (TDD) cho phần tiền và đặt phòng:** liệt kê các trường hợp nghiệp vụ, viết test, rồi mới viết code.
- **Đo coverage bằng JaCoCo:** chặn merge khi coverage của phần code mới dưới 80% (ngưỡng tham khảo, chỉnh theo thực tế); không chạy theo con số coverage toàn dự án.
- **Bảo vệ test của tính năng đã duyệt:** thư mục test nằm trong file CODEOWNERS, mọi pull request sửa hoặc xóa test cũ cần bạn duyệt riêng và ghi lý do (chỉ khi nghiệp vụ thật sự đổi).
- **Không sửa test để CI xanh:** AI hay có xu hướng sửa test cho khớp với code sai; khi review, kiểm tra phần thay đổi trong thư mục test trước tiên.
- **Giữ test nhanh:** unit test dưới 1 phút, cả bộ CI dưới 10 phút, để không ai muốn bỏ qua. Gắn `@Tag` theo nhóm (booking, billing, auth) để chạy nhanh nhóm liên quan khi đang code.

Sau bước 4, bạn được ghi lại "zero-downtime deployment" vào CV và giải thích được nó.

## Kế hoạch theo tuần

Khoảng 14 tuần với 8–10 giờ mỗi tuần. Backend và DevOps xong trong 10 tuần đầu, đủ để đưa vào CV và đi phỏng vấn; web và app làm sau.

| Tuần | Kết quả | Tự làm (để học) | AI hỗ trợ (để nhanh) |
| --- | --- | --- | --- |
| 1 | Khởi tạo project, Docker Compose, Flyway, schema đầu tiên, khung test (JUnit, Testcontainers, JaCoCo) | Thiết kế bảng và index | Cấu hình Gradle/Maven, file compose |
| 2 | Đăng nhập JWT, 3 vai trò | Hiểu luồng filter của Spring Security | Code tạo và đọc token |
| 3 | CRUD tầng, loại phòng, phòng, bảng giá; Swagger | Validation, xử lý lỗi tập trung | DTO, mapper, controller lặp lại |
| 4 | `PriceCalculator` và unit test | Toàn bộ: logic giá theo giờ, qua đêm, ngày | Gợi ý thêm test case biên |
| 5–6 | Đặt phòng, check-in, đổi phòng, check-out | Chặn đặt trùng bằng locking; test 2 thread song song | Review code sau khi tự viết xong |
| 7 | Dịch vụ, hóa đơn, báo cáo doanh thu | Query báo cáo, đọc `EXPLAIN` | — |
| 8 | CI trên GitHub Actions, integration test với Testcontainers | Hiểu từng bước trong pipeline | Viết file workflow YAML |
| 9 | Deploy VPS, Nginx HTTPS, zero-downtime | Script blue-green, xử lý migration | Tra cứu cấu hình Nginx |
| 10 | Redis cache, sửa N+1, load test k6, Prometheus + Grafana | Đo trước và sau, tìm điểm nghẽn | Dashboard Grafana mẫu |
| 11–13 | Web quản lý bằng React | Luồng đăng nhập, gọi API | Phần lớn giao diện |
| 14+ | App di động cho chủ khách sạn | Gọi API, push notification | Phần lớn giao diện |

Cuối tuần 10: viết README có sơ đồ kiến trúc, ảnh Grafana, kết quả load test và 3–5 ADR (quyết định kiến trúc), rồi đưa dự án vào CV với số liệu thật.

Giai đoạn 3 (sau tuần 14, khoảng 3–4 tháng), theo thứ tự rủi ro tăng dần:

1. Chủ doanh nghiệp tự sửa giá và chính sách, có lịch sử thay đổi.
2. Đăng ký doanh nghiệp, tải giấy phép lên S3 private, màn hình admin duyệt.
3. Web/app cho khách tìm và đặt phòng (chưa thanh toán, khách sạn xác nhận thủ công).
4. Gói thuê bao và thu phí chủ doanh nghiệp.
5. Thanh toán đặt cọc online và hoàn tiền: làm cuối cùng vì đụng tiền thật; dùng môi trường sandbox của cổng thanh toán trước.

Trước khi mở cho khách thật: luật sư duyệt điều khoản, kiểm thử bảo mật, và có kế hoạch sao lưu đã thử khôi phục.

## Quy trình làm việc với Claude

Claude điều phối và làm việc như một đội, còn bạn là tech lead kiêm chủ sản phẩm: duyệt mọi thay đổi và chịu trách nhiệm production. Chính việc điều phối và review này là kỹ năng tech lead bạn cần luyện.

| Vai trò | Ai đảm nhận | Việc cụ thể | Bạn kiểm soát |
| --- | --- | --- | --- |
| Giám đốc dự án, phân tích nghiệp vụ | Claude (một Project riêng chứa tài liệu này) | Viết đặc tả tính năng, chia thành issue có tiêu chí hoàn thành, ước lượng, theo dõi tiến độ | Chọn việc nào làm trước, chốt phạm vi |
| Kiến trúc sư | Claude | Đề xuất thiết kế, so sánh phương án, viết nháp ADR | Quyết định cuối cùng và ký tên vào ADR |
| Lập trình viên | Claude Code | Nhận từng issue, code trên nhánh riêng, viết test, mở pull request | Review từng dòng, merge vào develop; chỉ bạn đưa lên test và `main` |
| Kiểm thử (QA) | Claude Code (phiên riêng, không phải phiên đã viết code) | Viết thêm test biên, tìm lỗi, review bảo mật | Chấp nhận hoặc yêu cầu sửa |
| DevOps | Claude Code + GitHub Actions | Viết workflow CI/CD, Dockerfile, cấu hình Nginx | Giữ secret production, tự bấm deploy lần đầu |
| Thiết kế giao diện | Claude (thiết kế và mockup) | Màn hình web, app, luồng đặt phòng | Chọn phương án, test với chủ khách sạn thật |
| Tài liệu, marketing, pháp lý | Claude | README, hướng dẫn sử dụng, nội dung quảng bá, nháp điều khoản | Luật sư duyệt pháp lý; bạn duyệt mọi thứ gửi ra ngoài |

Luồng một tính năng:

1. Claude viết đặc tả và chia issue; bạn duyệt.
2. Claude Code làm từng issue trên nhánh riêng và mở pull request.
3. CI chạy test; đỏ thì Claude Code sửa.
4. Phiên Claude Code khác review; sau đó bạn review và đọc hiểu từng dòng. Không đạt thì quay lại bước 2.
5. Bạn merge vào develop, môi trường dev tự cập nhật. Gộp đủ tính năng thì đưa lên test cho lễ tân thật dùng thử; họ đồng ý thì đưa lên main, deploy production và kiểm tra dashboard.

Quy tắc giữ quyền kiểm soát:

- Repo có file `CLAUDE.md` ghi quy ước code, cấu trúc thư mục, cách chạy test, để mọi phiên Claude Code làm thống nhất; file này cũng ghi rõ: mỗi thay đổi phải kèm test, không được sửa hay xóa test cũ để CI xanh.
- Nhánh `main`, test và develop đều được bảo vệ: chỉ bạn merge, bắt buộc CI xanh; chỉ lên main sau khi người dùng thử trên test đồng ý.
- Claude không được giữ mật khẩu production, khóa cổng thanh toán hay dữ liệu khách thật; dùng dữ liệu giả khi phát triển.
- Các bài toán trong mục "Bài toán kỹ thuật cần tự giải" vẫn do bạn tự làm: nếu giao cả cho AI, dự án chạy nhưng bạn không lớn lên và không trả lời được khi phỏng vấn.

### Tiết kiệm hạn mức theo vai trò

Gói Pro dùng chung một hạn mức cho cả chat và Claude Code, tính theo phiên 5 giờ và theo tuần. Mỗi vai trò dùng model nhỏ nhất đủ làm tốt việc của nó; Opus chỉ dành cho quyết định khó.

| Vai trò | Model mặc định | Chuyển sang Opus khi | Việc cho Haiku |
| --- | --- | --- | --- |
| Giám đốc dự án (chat) | Sonnet | Thiết kế một module mới, đổi kiến trúc | Tóm tắt, soạn issue từ mẫu có sẵn |
| Kiến trúc sư | Opus | — | — |
| Lập trình viên (Claude Code) | Sonnet | Lỗi khó đã thử 2 lần không sửa được | Đổi tên, format, viết commit message |
| Kiểm thử (QA) | Sonnet | Review khóa dữ liệu, tiền, bảo mật | — |
| DevOps | Sonnet | Thiết kế deploy zero-downtime lần đầu | Đọc và tóm tắt log |
| Tài liệu, marketing | Sonnet | — | Sửa chính tả, dịch, định dạng |

Quy tắc tiết kiệm:

- **Mỗi issue một phiên:** xong việc gõ `/clear`; phiên dài thì gõ `/compact` để rút gọn lịch sử. Mọi lần gọi đều gửi lại toàn bộ lịch sử, nên lịch sử càng dài càng tốn.
- **Giao việc cụ thể:** nêu tên file và việc cần làm; không yêu cầu "xem toàn bộ dự án".
- **Giữ `CLAUDE.md` ngắn** (dưới khoảng 150 dòng): file này được gửi kèm mọi lần gọi.
- **Chạy test có chọn lọc khi đang sửa:** chạy test của class liên quan (`mvn -q test -Dtest=PriceCalculatorTest`), chỉ chạy `mvn verify` đầy đủ trước khi mở pull request.
- **Log ngắn:** dùng `mvn -q`, chỉ đọc phần lỗi cuối, không dán cả log dài vào hội thoại.
- **Chat cũng tốn hạn mức:** sang chủ đề mới thì mở cuộc chat mới thay vì nối dài một cuộc.
- **Theo dõi hằng ngày bằng `/usage`:** phần trăm của tuần không nên vượt quá khoảng 14% nhân số ngày đã qua; vượt thì chuyển nhiều việc hơn sang Sonnet và Haiku.
- **Usage credits để tắt:** hết hạn mức thì chờ làm mới, không phát sinh tiền ngoài gói.
- **Khi dự án lớn hơn:** tạo subagent riêng cho từng vai trò trong thư mục `.claude/agents/`, mỗi subagent khai báo sẵn model của nó, để việc chọn model không phụ thuộc vào trí nhớ.

## Nguồn

- [SHOTEL Quản Lý Khách Sạn – App Store](https://apps.apple.com/vn/app/shotel-qu%E1%BA%A3n-l%C3%BD-kh%C3%A1ch-s%E1%BA%A1n/id1444842070?l=vi)
- [Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15 – Ngân hàng Nhà nước](https://sbv.gov.vn/documents/20117/1445080/T%C3%A0i%20li%E1%BB%87u%20gi%E1%BB%9Bi%20thi%E1%BB%87u%20Lu%E1%BA%ADt%20B%E1%BA%A3o%20v%E1%BB%87%20d%E1%BB%AF%20li%E1%BB%87u%20c%C3%A1%20nh%C3%A2n.docx.docx/1334c638-924f-58e2-f754-998f8ba38e5d)
- [Nghị định 356/2025/NĐ-CP – EY Vietnam](https://www.ey.com/content/dam/ey-unified-site/ey-com/vi-vn/technical/tax/documents/ey-vietnam-legal-alert-march-2026-decree-no356-2025-nd-cp-providing-detailed-guidance-for-implementation-of-personal-data-protection-law-viet.pdf)
- [Cổng khai báo lưu trú chung từ 21/5/2026 – Saigon Times](https://thesaigontimes.vn/saigontimes/bo-cong-an-hop-nhat-he-thong-khai-bao-luu-tru-va-tam-tru-nguoi-nuoc-ngoai/)
