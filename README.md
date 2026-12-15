# Hotel Management — Backend API

Hệ thống quản lý khách sạn, nhà nghỉ: sơ đồ phòng, đặt phòng, nhận/trả phòng, tính tiền theo giờ/đêm/ngày, dịch vụ, hóa đơn, báo cáo.

**Stack:** Java 21 · Spring Boot 4 · Spring Data JPA · MySQL 8.4 · Flyway · Redis · Docker · GitHub Actions · Testcontainers · JaCoCo

## Cần cài trên máy
- JDK 21 (Temurin)
- Docker Desktop (đang chạy)
- Maven 3.9+ hoặc IntelliJ IDEA (có sẵn Maven)
- Git

## Chạy lần đầu
```bash
# 1. Tạo file cấu hình local
cp .env.example .env

# 2. Bật MySQL + Redis
docker compose up -d

# 3. (Một lần) tạo Maven Wrapper để mọi máy build cùng phiên bản Maven
mvn -N wrapper:wrapper

# 4. Build + chạy toàn bộ test
./mvnw verify          # Windows: mvnw.cmd verify

# 5. Chạy app
./mvnw spring-boot:run
```
Kiểm tra: mở http://localhost:8080/actuator/health → `{"status":"UP"}`.

## Nhánh và môi trường
| Nhánh | Môi trường | Ghi chú |
|---|---|---|
| `feature/*` | local + CI | Mỗi issue một nhánh |
| `develop` | dev | Merge qua pull request |
| `test` | test (UAT) | Người dùng thử |
| `main` | production | Chỉ merge từ `test` sau khi người dùng đồng ý |
| `hotfix/*` | — | Tách từ `main`, merge ngược về `test` và `develop` |

## Quy ước
- Thay đổi schema: thêm file `src/main/resources/db/migration/V{n}__mo_ta.sql`, không sửa file cũ.
- Quyết định kiến trúc: ghi vào `docs/adr/`.
- Quy ước cho Claude Code: xem `CLAUDE.md`.

---

## Việc tuần 1
- [ ] Tạo repo GitHub cá nhân, đẩy code lên
- [ ] Tạo nhánh `develop` và `test` từ `main`
- [ ] Bật branch protection cho `main`, `test`, `develop`: bắt buộc pull request, bắt buộc CI xanh, bắt buộc Code Owners duyệt
- [ ] Sửa `YOUR_GITHUB_USERNAME` trong `.github/CODEOWNERS`
- [ ] `docker compose up -d` và `./mvnw verify` chạy xanh trên máy
- [ ] **Tự viết** `V1__init_schema.sql` (danh sách bảng ở trong file), chạy lại `./mvnw verify`
- [ ] Mở pull request đầu tiên `feature/1-schema-v1` → `develop`, nhờ Claude review
