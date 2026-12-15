# ADR 0001: Chọn stack backend

- Trạng thái: Đã chấp nhận
- Ngày: 2026-12-15

## Bối cảnh
Hệ thống quản lý khách sạn cho nhà nghỉ, khách sạn nhỏ; sau này mở rộng thành nền tảng nhiều khách sạn có khách đặt phòng online. Một người phát triển chính, có AI hỗ trợ. Mục tiêu phụ: dự án portfolio cho vị trí Java backend.

## Quyết định
- Java 21 + Spring Boot 4, Spring Data JPA
- MySQL 8.4, schema quản lý bằng Flyway
- Một ứng dụng duy nhất (modular monolith, chia package theo tính năng), chưa tách microservice
- Test tích hợp bằng Testcontainers với MySQL thật

## Lý do
- Đúng stack nhà tuyển dụng Java tìm; đã quen MySQL.
- Một người làm: monolith dễ phát triển, deploy, debug hơn nhiều so với microservice. Chia package theo tính năng để sau này tách được nếu thật sự cần.
- Flyway giúp schema có lịch sử, chạy giống nhau trên dev, test, production.

## Hệ quả
- Phải giữ ranh giới giữa các package tính năng (không gọi thẳng repository của tính năng khác).
- Cần Docker trên máy để chạy test.
