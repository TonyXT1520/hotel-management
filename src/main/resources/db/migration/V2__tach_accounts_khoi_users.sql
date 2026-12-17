CREATE TABLE accounts(
    id bigint primary key auto_increment,
    email varchar(255),
    phone varchar(20),
    password_hash varchar(255) not null,
    status varchar(20) NOT NULL default 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_accounts_email UNIQUE (email),
    CONSTRAINT uk_accounts_phone UNIQUE (phone),
    CONSTRAINT ck_accounts_email_or_phone CHECK ( email IS NOT NULL OR phone IS NOT NULL ),
    CONSTRAINT ck_accounts_status CHECK ( status IN ('ACTIVE', 'LOCKED') )
);

ALTER TABLE users ADD COLUMN account_id bigint NOT NULL;

ALTER TABLE users ADD CONSTRAINT fk_users_account
    FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE RESTRICT;

ALTER TABLE users ADD INDEX idx_users_hotel (hotel_id);

ALTER TABLE users DROP INDEX uk_users_hotel_username;

ALTER TABLE users DROP COLUMN username, DROP COLUMN password_hash;

ALTER TABLE users ADD CONSTRAINT uk_users_account_hotel UNIQUE (account_id, hotel_id);
