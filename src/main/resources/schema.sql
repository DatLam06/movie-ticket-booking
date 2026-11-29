    -- ========================================================
    -- 0. TẠO CƠ SỞ DỮ LIỆU
    -- ========================================================
    CREATE DATABASE IF NOT EXISTS movie_ticket_booking
		CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
	USE movie_ticket_booking;

    -- ========================================================
    -- 1. XÓA BẢNG CŨ THEO THỨ TỰ
    -- ========================================================
    DROP TABLE IF EXISTS BookingCombo;
	DROP TABLE IF EXISTS Combo;
	DROP TABLE IF EXISTS Payment;
	DROP TABLE IF EXISTS BookingDetail;
	DROP TABLE IF EXISTS Booking;
	DROP TABLE IF EXISTS Showtime;
	DROP TABLE IF EXISTS Seat;
	DROP TABLE IF EXISTS Room;
	DROP TABLE IF EXISTS Cinema;
	DROP TABLE IF EXISTS Movie_Genre;
	DROP TABLE IF EXISTS Genre;
	DROP TABLE IF EXISTS Movie;
	DROP TABLE IF EXISTS Users;
	DROP TABLE IF EXISTS Role;

    -- ========================================================
    -- 2. TẠO BẢNG (ENGINE=InnoDB CẦN THIẾT CHO TRANSACTION)
    -- ========================================================

    CREATE TABLE Role
    (
        role_id   INT AUTO_INCREMENT PRIMARY KEY,
        role_name VARCHAR(50) NOT NULL UNIQUE
    ) ENGINE=InnoDB;

    CREATE TABLE Users
    (
        user_id    INT AUTO_INCREMENT PRIMARY KEY,
        role_id    INT          NOT NULL,
        full_name  VARCHAR(100) NOT NULL,
        email      VARCHAR(100) NOT NULL UNIQUE,
        password   VARCHAR(255) NOT NULL,
        phone      VARCHAR(20) NULL,
        created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
        status     VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
        CHECK (status IN ('ACTIVE', 'LOCKED')),
        FOREIGN KEY (role_id) REFERENCES Role (role_id)
    ) ENGINE=InnoDB;

    CREATE TABLE Movie
    (
        movie_id     INT AUTO_INCREMENT PRIMARY KEY,
        title        VARCHAR(200) NOT NULL,
        description  TEXT NULL,
        duration     INT          NOT NULL,
        CHECK (duration > 0),
        release_date DATE NULL,
        director     VARCHAR(100) NULL,
        actors       TEXT NULL,
        age_rating   VARCHAR(20) NULL,
        poster_url   VARCHAR(500) NULL,
        status       VARCHAR(30)  NOT NULL DEFAULT 'COMING_SOON',
        CHECK (status IN ('COMING_SOON', 'NOW_SHOWING', 'ENDED'))
    ) ENGINE=InnoDB;

    CREATE TABLE Genre
    (
        genre_id   INT AUTO_INCREMENT PRIMARY KEY,
        genre_name VARCHAR(100) NOT NULL UNIQUE
    ) ENGINE=InnoDB;

    CREATE TABLE Movie_Genre
    (
        movie_id INT NOT NULL,
        genre_id INT NOT NULL,
        PRIMARY KEY (movie_id, genre_id),
        FOREIGN KEY (movie_id) REFERENCES Movie (movie_id),
        FOREIGN KEY (genre_id) REFERENCES Genre (genre_id)
    ) ENGINE=InnoDB;

    CREATE TABLE Cinema
    (
        cinema_id   INT AUTO_INCREMENT PRIMARY KEY,
        cinema_name VARCHAR(150) NOT NULL,
        address     VARCHAR(255) NOT NULL,
        city        VARCHAR(100) NULL,
        phone       VARCHAR(20) NULL,
        status      VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
    ) ENGINE=InnoDB;

    CREATE TABLE Room
    (
        room_id       INT AUTO_INCREMENT PRIMARY KEY,
        cinema_id     INT          NOT NULL,
        room_name     VARCHAR(100) NOT NULL,
        total_rows    INT          NOT NULL,
        CHECK (total_rows > 0),
        seats_per_row INT          NOT NULL,
        CHECK (seats_per_row > 0),
        capacity      INT          NOT NULL,
        room_type     VARCHAR(50)  NOT NULL DEFAULT '2D',
        CHECK (room_type IN ('2D', '3D', 'IMAX')),
        UNIQUE (cinema_id, room_name),
        FOREIGN KEY (cinema_id) REFERENCES Cinema (cinema_id)
    ) ENGINE=InnoDB;

    CREATE TABLE Seat
    (
        seat_id     INT AUTO_INCREMENT PRIMARY KEY,
        room_id     INT         NOT NULL,
        seat_number VARCHAR(10) NOT NULL,
        row_label   VARCHAR(10) NOT NULL,
        col_number  INT         NOT NULL,
        seat_type   VARCHAR(30) NOT NULL DEFAULT 'NORMAL',
        CHECK (seat_type IN ('NORMAL', 'VIP', 'COUPLE')),
        status      VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
        CHECK (status IN ('ACTIVE', 'INACTIVE')),
        UNIQUE (room_id, seat_number),
        UNIQUE (room_id, row_label, col_number),
        FOREIGN KEY (room_id) REFERENCES Room (room_id)
    ) ENGINE=InnoDB;

    CREATE TABLE Showtime
    (
        showtime_id  INT AUTO_INCREMENT PRIMARY KEY,
        movie_id     INT            NOT NULL,
        room_id      INT            NOT NULL,
        start_time   DATETIME       NOT NULL,
        end_time     DATETIME       NOT NULL,
        CHECK (end_time > start_time),
        ticket_price DECIMAL(12, 0) NOT NULL,
        CHECK (ticket_price >= 0),
        status       VARCHAR(30)    NOT NULL DEFAULT 'AVAILABLE',
        CHECK (status IN ('AVAILABLE', 'CANCELLED', 'ENDED')),
        FOREIGN KEY (movie_id) REFERENCES Movie (movie_id),
        FOREIGN KEY (room_id) REFERENCES Room (room_id)
    ) ENGINE=InnoDB;

    CREATE TABLE Booking
    (
        booking_id   INT AUTO_INCREMENT PRIMARY KEY,
        user_id      INT            NOT NULL,
        showtime_id  INT            NOT NULL,
        booking_code VARCHAR(50)    NOT NULL UNIQUE,
        booking_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
        total_amount DECIMAL(12, 0) NOT NULL,
        CHECK (total_amount >= 0),
        status       VARCHAR(30)    NOT NULL DEFAULT 'PENDING',
        CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')),
        expires_at   DATETIME NULL,
        FOREIGN KEY (user_id) REFERENCES Users (user_id),
        FOREIGN KEY (showtime_id) REFERENCES Showtime (showtime_id)
    ) ENGINE=InnoDB;

    CREATE TABLE BookingDetail
    (
        booking_detail_id INT AUTO_INCREMENT PRIMARY KEY,
        booking_id        INT            NOT NULL,
        seat_id           INT            NOT NULL,
        price             DECIMAL(12, 0) NOT NULL,
        CHECK (price >= 0),
        ticket_code       VARCHAR(50)    NOT NULL UNIQUE,
        checked_in_at     DATETIME NULL,
        UNIQUE (booking_id, seat_id),
        FOREIGN KEY (booking_id) REFERENCES Booking (booking_id),
        FOREIGN KEY (seat_id) REFERENCES Seat (seat_id)
    ) ENGINE=InnoDB;

    CREATE TABLE Payment
    (
        payment_id       INT AUTO_INCREMENT PRIMARY KEY,
        booking_id       INT            NOT NULL,
        payment_method   VARCHAR(50)    NOT NULL,
        payment_time     DATETIME NULL,
        amount           DECIMAL(12, 0) NOT NULL,
        CHECK (amount >= 0),
        transaction_code VARCHAR(100) NULL,
        status           VARCHAR(30)    NOT NULL DEFAULT 'PENDING',
        CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED')),
        FOREIGN KEY (booking_id) REFERENCES Booking (booking_id)
    ) ENGINE=InnoDB;
    
    CREATE TABLE Combo
	(
		combo_id    INT AUTO_INCREMENT PRIMARY KEY,
		name        VARCHAR(120)   NOT NULL,
		description VARCHAR(255)   NULL,
		price       DECIMAL(12, 0) NOT NULL,
		CHECK (price >= 0),
		image_url   VARCHAR(255)   NULL,
		status      VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
		CHECK (status IN ('ACTIVE', 'INACTIVE'))
	) ENGINE=InnoDB;

	CREATE TABLE BookingCombo
	(
		booking_combo_id INT AUTO_INCREMENT PRIMARY KEY,
		booking_id       INT            NOT NULL,
		combo_id         INT            NOT NULL,
		quantity         INT            NOT NULL,
		CHECK (quantity > 0),
		unit_price       DECIMAL(12, 0) NOT NULL,
		CHECK (unit_price >= 0),
		subtotal         DECIMAL(12, 0) NOT NULL,
		CHECK (subtotal >= 0),
		CONSTRAINT fk_bc_booking FOREIGN KEY (booking_id) REFERENCES Booking (booking_id) ON DELETE CASCADE,
		CONSTRAINT fk_bc_combo FOREIGN KEY (combo_id) REFERENCES Combo (combo_id),
		CONSTRAINT uq_booking_combo UNIQUE (booking_id, combo_id)
	) ENGINE=InnoDB;

    -- ========================================================
    -- 3. TẠO CÁC CHỈ MỤC (INDEX) TỐI ƯU TRUY VẤN
    -- ========================================================
    CREATE INDEX idx_showtime_room_start ON Showtime (room_id, start_time);
    CREATE INDEX idx_showtime_movie_start ON Showtime (movie_id, start_time);
    CREATE INDEX idx_booking_showtime_status ON Booking (showtime_id, status);
    CREATE INDEX idx_booking_status_expires ON Booking (status, expires_at);
    CREATE INDEX idx_booking_user ON Booking (user_id);
    CREATE INDEX idx_bookingdetail_seat ON BookingDetail (seat_id);
    CREATE INDEX idx_payment_booking ON Payment (booking_id);
    CREATE INDEX idx_bookingcombo_combo ON BookingCombo (combo_id);