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

CREATE TABLE hotels (
    id bigint primary key auto_increment,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(500),
    phone VARCHAR(30),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

CREATE TABLE users(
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

CREATE TABLE roles(
    id bigint primary key auto_increment,
    code varchar(50) not null unique -- OWNER, MANAGER, RECEPTIONIST, HOUSEKEEPING

);

CREATE TABLE user_roles(
    user_id bigint not null,
    role_id bigint not null,
    Primary Key (user_id,role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) references users(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) references roles(id) ON DELETE RESTRICT
);

CREATE TABLE floors(
    id bigint primary key auto_increment,
    hotel_id bigint not null ,
    name varchar(100) not null ,
    sort_order int not null default 0,
    CONSTRAINT fk_floors_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT
);

CREATE TABLE room_types(
    id bigint primary key auto_increment,
    hotel_id bigint not null ,
    name varchar(100) not null,
    capacity int not null default 2,
    constraint fk_room_type_hotel foreign key (hotel_id) references hotels(id) ON DELETE RESTRICT
);

CREATE TABLE rooms (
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

CREATE TABLE rate_plans (
    id bigint primary key auto_increment,
    hotel_id bigint not null ,
    room_type_id bigint not null ,
    kind varchar(30) not null ,
    first_hour_price decimal(12,2),
    next_hour_price decimal(12,2),
    valid_from DATETIME,
    valid_to DATETIME,
    price decimal(12,2),
    CONSTRAINT fk_rate_plans_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_rate_plans_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE RESTRICT,
    CONSTRAINT ck_rate_plans_kind CHECK ( kind IN ('HOURLY', 'OVERNIGHT', 'DAILY')),
    CONSTRAINT ck_rate_plans_price CHECK (
        (kind = 'HOURLY' AND first_hour_price IS NOT NULL AND next_hour_price IS NOT NULL)
            OR (kind IN ('OVERNIGHT', 'DAILY') AND price IS NOT NULL)
    )
);

CREATE TABLE guests (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    full_name varchar(255) not null,
    id_type varchar(100) not null,
    id_number varchar(50) not null,
    date_of_birth DATE not null,
    nationality varchar(100) not null default 'VIET NAM',
    phone varchar(50) not null,
    CONSTRAINT fk_guests_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT ck_guests_id_type CHECK ( id_type IN ('CCCD', 'PASSPORT') )
);

CREATE TABLE services (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    name varchar(100) not null,
    price decimal(12,2) not null default 0,
    unit varchar(100),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_services_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT
);

CREATE TABLE bookings (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    source varchar(100) not null,
    guest_id bigint not null,
    room_type_id bigint not null,
    room_id bigint,
    check_in_expected DATETIME not null,
    check_out_expected DATETIME not null,
    status varchar(100) not null,
    version INT NOT NULL DEFAULT 0,
    created_by bigint not null,
    created_at DATETIME(6) not null DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_bookings_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_guest FOREIGN KEY (guest_id) references guests(id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_room_type FOREIGN KEY (room_type_id) references room_types(id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_room FOREIGN KEY (room_id) references rooms(id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_created FOREIGN KEY (created_by) references users(id) ON DELETE RESTRICT,
    CONSTRAINT ck_bookings_source CHECK ( source IN ('WALK_IN', 'PHONE', 'ONLINE') ),
    CONSTRAINT ck_bookings_status CHECK ( status IN ('BOOKED', 'CHECKED_IN', 'OVERSTAY', 'CHECKED_OUT', 'CANCELLED')),
    CONSTRAINT ck_bookings_dates CHECK (check_out_expected > check_in_expected),
    INDEX idx_bookings_room_checkout (room_id, check_out_expected)
);

CREATE TABLE stays (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    booking_id bigint not null,
    room_id bigint NOT NULL,
    rate_plan_id bigint not null,
    status varchar(255) not null,
    actual_check_in DATETIME(6) NOT NULL,
    actual_check_out DATETIME(6),
    version INT NOT NULL DEFAULT 0,
    created_by bigint not null,
    CONSTRAINT fk_stays_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_stays_booking FOREIGN KEY (booking_id) references bookings(id) ON DELETE RESTRICT,
    CONSTRAINT fk_stays_created FOREIGN KEY (created_by) references users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_stays_rate_plan FOREIGN KEY (rate_plan_id) references rate_plans(id) ON DELETE RESTRICT,
    CONSTRAINT fk_stays_room FOREIGN KEY (room_id) references rooms(id) ON DELETE RESTRICT,
    CONSTRAINT ck_stays_status CHECK ( status IN ('IN_HOUSE', 'CHECKED_OUT') )
);

CREATE TABLE stay_guests (
    stay_id bigint not null,
    guest_id bigint not null,
    is_primary boolean not null default false,
    Primary Key (stay_id,guest_id),
    CONSTRAINT fk_sg_stay FOREIGN KEY (stay_id) references stays(id)  ON DELETE CASCADE,
    CONSTRAINT fk_sg_guest FOREIGN KEY (guest_id) references guests(id) ON DELETE RESTRICT
);

CREATE TABLE stay_services (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    stay_id bigint not null,
    service_id bigint not null,
    quantity int not null,
    unit_price decimal(12,2) not null,
    created_by bigint not null,
    created_at DATETIME(6) not null DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_stay_services_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_stay_services_stay FOREIGN KEY (stay_id) references stays(id) ON DELETE RESTRICT,
    CONSTRAINT fk_stay_services_service FOREIGN KEY (service_id) references services(id) ON DELETE RESTRICT,
    CONSTRAINT fk_stay_services_created FOREIGN KEY (created_by) references users(id) ON DELETE RESTRICT,
    CONSTRAINT ck_stay_services_quantity CHECK ( quantity > 0 )
);

CREATE TABLE invoices (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    booking_id bigint not null,
    guest_id bigint not null,
    invoice_no varchar(100) not null,
    status varchar(100) not null,
    room_amount decimal(12,2) not null,
    service_amount decimal(12,2) NOT NULL DEFAULT 0,
    discount decimal(12,2) NOT NULL DEFAULT 0,
    total decimal(12,2) not null,
    policy_snapshot JSON,
    created_by bigint not null,
    created_at DATETIME(6) not null DEFAULT CURRENT_TIMESTAMP(6),
    issued_at DATETIME(6),
    CONSTRAINT fk_invoices_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_invoices_booking FOREIGN KEY (booking_id) references bookings(id) ON DELETE RESTRICT,
    CONSTRAINT fk_invoices_guest FOREIGN KEY (guest_id) references guests(id) ON DELETE RESTRICT,
    CONSTRAINT fk_invoices_created FOREIGN KEY (created_by) references users(id) ON DELETE RESTRICT,
    CONSTRAINT ck_invoices_status CHECK ( status IN ('DRAFT', 'ISSUED', 'VOID') ),
    CONSTRAINT ck_invoices_total CHECK ( total = room_amount + service_amount -discount ),
    CONSTRAINT uk_invoices_hotel_invoice_no UNIQUE (hotel_id, invoice_no)
);

CREATE TABLE payments (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    booking_id bigint,
    invoice_id bigint,
    kind varchar(100) not null,
    method varchar(100) not null default 'CASH',
    amount decimal(12,2) not null,
    paid_at DATETIME(6) not null,
    created_by bigint not null,
    CONSTRAINT fk_payments_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) references bookings(id) ON DELETE RESTRICT,
    CONSTRAINT fk_payments_invoice FOREIGN KEY (invoice_id) references invoices(id) ON DELETE RESTRICT,
    CONSTRAINT fk_payments_created FOREIGN KEY (created_by) references users(id) ON DELETE RESTRICT,
    CONSTRAINT ck_payments_kind CHECK ( kind IN ('DEPOSIT', 'PAYMENT', 'REFUND') ),
    CONSTRAINT ck_payments_method CHECK ( method IN ('CASH', 'CARD', 'TRANSFER') ),
    CONSTRAINT ck_payments_target CHECK (booking_id IS NOT NULL OR invoice_id IS NOT NULL),
    CONSTRAINT ck_payments_amount CHECK ( amount > 0 )
);

CREATE TABLE housekeeping_logs (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    room_id bigint not null,
    status varchar(100) not null default 'DIRTY',
    done_by bigint not null,
    done_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_housekeeping_logs_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_housekeeping_logs_room FOREIGN KEY (room_id) references rooms(id) ON DELETE RESTRICT,
    CONSTRAINT fk_housekeeping_logs_done_by FOREIGN KEY (done_by) references users(id) ON DELETE RESTRICT,
    CONSTRAINT ck_housekeeping_logs_status CHECK ( status IN ('DIRTY', 'CLEAN'))
);

CREATE TABLE audit_logs (
    id bigint primary key auto_increment,
    hotel_id bigint not null,
    actor_id bigint not null,
    actor_roles varchar(100) not null,
    action varchar(255) not null,
    entity_type varchar(50),
    entity_id bigint not null,
    before_json JSON,
    after_json JSON,
    reason varchar(200),
    ip varchar(100),
    created_at DATETIME(6) not null DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_audit_logs_hotel FOREIGN KEY (hotel_id) references hotels(id) ON DELETE RESTRICT,
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_id) references users(id) ON DELETE RESTRICT
);


