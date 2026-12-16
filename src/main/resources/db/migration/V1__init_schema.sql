-- =====================================================================
-- V1: schema dau tien. PHAN NAY BAN TU VIET (muc tieu hoc cua tuan 1).
-- Tham khao bang "Thiet ke database" trong tai lieu thiet ke du an.
--
-- Viec can lam:
--   [ ] hotels, users, roles, user_roles
--   [ ] floors, room_types, rooms (co cot version cho optimistic locking)
--   [ ] rate_plans (HOURLY / OVERNIGHT / DAILY), tien dung DECIMAL(15,2)
--   [ ] guests, bookings (source, room_type_id, room_id NULL), stays (booking_id NOT NULL), stay_guests
--   [ ] services, stay_services (luu unit_price tai thoi diem ban)
--   [ ] invoices (gan booking_id), payments (DEPOSIT / PAYMENT / REFUND), housekeeping_logs
--   [ ] audit_logs (chi INSERT, khong UPDATE/DELETE)
--   [ ] Index: bookings(room_id, check_out_expected)
--
-- Quy uoc:
--   - Ten bang so nhieu, snake_case; khoa chinh BIGINT AUTO_INCREMENT
--   - Moi bang nghiep vu co hotel_id
--   - ON DELETE RESTRICT, tru users->user_roles va stays->stay_guests la CASCADE
--   - CHECK: bookings.check_out_expected > check_in_expected; rate_plans theo kind
--   - Thoi gian luu UTC (DATETIME(6)), created_at / updated_at
--   - ENGINE=InnoDB, utf8mb4
--   - Da chay len moi truong nao roi thi KHONG sua file nay nua;
--     thay doi tiep theo viet vao V2__..., V3__...
--
-- Viet xong: chay ./mvnw verify, roi nho Claude review.
-- =====================================================================

CREATE table hotels (
    id bigint primary key auto_increment,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(500),
    phone VARCHAR(30),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

CREATE table users(
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    username varchar(255) not null,
    password_hash varchar(255) not null,
    full_name varchar(255) not null,
    status varchar(100) not null default 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_users_hotel FOREIGN KEY (hotel_id) REFERENCES hotels(id) ON DELETE RESTRICT,
    CONSTRAINT uk_users_hotel_username UNIQUE (hotel_id, username),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'LOCKED'))
);

CREATE table roles(
    id bigint primary key auto_increment,
    code varchar(50) not null unique -- OWNER, MANAGER, RECEPTIONIST, HOUSEKEEPING

);

CREATE table user_roles(
    user_id bigint not null,
    role_id bigint not null,
    Primary Key (user_id,role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) references users(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) references roles(id) ON DELETE RESTRICT
);

CREATE table floors(
    id bigint primary key auto_increment,
    hotel_id bigint not null ,
    name varchar(100) not null ,
    sort_order int not null default 0,
    CONSTRAINT fk_floors_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT
);

CREATE table room_types(
    id bigint primary key auto_increment,
    hotel_id bigint not null ,
    name varchar(100) not null,
    capacity int not null default 2,
    constraint fk_room_type_hotel foreign key (hotel_id) references hotels(id) ON DELETE RESTRICT
);

CREATE table rooms (
    id bigint primary key auto_increment,
    hotel_id bigint not null ,
    floor_id bigint not null ,
    room_type_id bigint not null,
    code varchar(30) not null,
    status varchar(30) not null default 'AVAILABLE', -- AVAILABLE, OCCUPIED, RESERVED, DIRTY
    version bigint not null default 0,
    CONSTRAINT fk_rooms_hotel foreign key (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_rooms_floor foreign key (floor_id) references floors(id) ON DELETE RESTRICT,
    CONSTRAINT fk_rooms_room_type foreign key (room_type_id) references room_types(id) ON DELETE RESTRICT,
    CONSTRAINT uk_rooms_hotel_code unique (hotel_id, code),
    CONSTRAINT ck_rooms_status CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'RESERVED', 'DIRTY'))
);

INSERT INTO roles (id, code) VALUES
(1, 'OWNER'),
(2, 'MANAGER'),
(3, 'RECEPTIONIST'),
(4, 'HOUSEKEEPING');


