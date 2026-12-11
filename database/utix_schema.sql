-- UTix Java Console schema. Target: MySQL 8.0.16+ / InnoDB.
CREATE DATABASE IF NOT EXISTS utix CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE utix;

CREATE TABLE IF NOT EXISTS students (
    id INT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_salt CHAR(32) NOT NULL,
    password_hash CHAR(64) NOT NULL,
    password_iterations INT NOT NULL DEFAULT 600000,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_students_email (email),
    CONSTRAINT chk_students_email CHECK (email LIKE '%@chitkara.edu.in'),
    CONSTRAINT chk_students_password_iterations CHECK (password_iterations BETWEEN 100000 AND 2000000)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS organizers (
    id INT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    organization VARCHAR(160) NOT NULL,
    password_salt CHAR(32) NOT NULL,
    password_hash CHAR(64) NOT NULL,
    password_iterations INT NOT NULL DEFAULT 600000,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_organizers_email (email),
    CONSTRAINT chk_organizers_email CHECK (email LIKE '%@chitkara.edu.in'),
    CONSTRAINT chk_organizers_password_iterations CHECK (password_iterations BETWEEN 100000 AND 2000000)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS events (
    id INT NOT NULL AUTO_INCREMENT,
    event_code VARCHAR(30) NOT NULL,
    title VARCHAR(180) NOT NULL,
    category ENUM('Technical','Cultural','Sports','Workshops') NOT NULL,
    description TEXT NOT NULL,
    event_date DATE NOT NULL,
    event_time VARCHAR(30) NOT NULL,
    venue VARCHAR(180) NOT NULL,
    price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    capacity INT NULL,
    proposal_code VARCHAR(30) NULL,
    is_published TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_events_code (event_code),
    UNIQUE KEY uq_events_proposal (proposal_code),
    KEY ix_events_category_date (category,event_date),
    KEY ix_events_published_date (is_published,event_date),
    CONSTRAINT chk_events_price CHECK (price >= 0),
    CONSTRAINT chk_events_capacity CHECK (capacity IS NULL OR capacity >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
    id INT NOT NULL AUTO_INCREMENT,
    student_id INT NOT NULL,
    event_id INT NOT NULL,
    ticket_ref VARCHAR(24) NULL,
    price_paid DECIMAL(10,2) NOT NULL,
    status ENUM('ACTIVE','CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    active_student_id INT GENERATED ALWAYS AS (CASE WHEN status='ACTIVE' THEN student_id ELSE NULL END) STORED,
    booked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_bookings_ticket_ref (ticket_ref),
    UNIQUE KEY uq_bookings_active_student_event (active_student_id,event_id),
    KEY ix_bookings_event_status (event_id,status),
    CONSTRAINT fk_bookings_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_bookings_event FOREIGN KEY (event_id) REFERENCES events(id),
    CONSTRAINT chk_bookings_price CHECK (price_paid >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS event_proposals (
    id INT NOT NULL AUTO_INCREMENT,
    organizer_id INT NOT NULL,
    title VARCHAR(180) NOT NULL,
    category ENUM('Technical','Cultural','Sports','Workshops') NOT NULL,
    event_date DATE NOT NULL,
    event_time VARCHAR(30) NOT NULL,
    venue VARCHAR(180) NOT NULL,
    contact_name VARCHAR(120) NOT NULL,
    contact_email VARCHAR(254) NOT NULL,
    description TEXT NOT NULL,
    status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP NULL,
    reviewer_note VARCHAR(500) NULL,
    PRIMARY KEY (id),
    KEY ix_proposals_owner_status (organizer_id,status),
    KEY ix_proposals_review_queue (status,submitted_at),
    CONSTRAINT fk_proposals_organizer FOREIGN KEY (organizer_id) REFERENCES organizers(id),
    CONSTRAINT chk_proposals_contact_email CHECK (contact_email LIKE '%@chitkara.edu.in')
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS contact_messages (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone VARCHAR(40) NULL,
    enquiry_type VARCHAR(80) NOT NULL,
    subject VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY ix_contact_submitted (submitted_at),
    CONSTRAINT chk_contact_email CHECK (email LIKE '%@chitkara.edu.in')
) ENGINE=InnoDB;

-- Sample events copied from UTix public/events.json. These are historic demo
-- records; they are not current event announcements. Capacity was not supplied.
INSERT IGNORE INTO events(event_code,title,category,description,event_date,event_time,venue,price,capacity,is_published) VALUES
('e1','TechX Hackathon 2026','Technical','A 24-hour coding challenge for builders, designers and innovators.','2026-08-22','9:00 AM','Exploretorium',199.00,NULL,1),
('e2','Rhythm Night','Cultural','Music, dance and live performances by Chitkara students.','2026-08-28','6:00 PM','Main Auditorium',149.00,NULL,1),
('e3','Campus Football Cup','Sports','Cheer for campus teams in the inter-department football finals.','2026-09-03','4:00 PM','University Ground',0.00,NULL,1),
('e4','UI/UX Design Sprint','Workshops','Learn research, wireframing and prototyping through a practical sprint.','2026-09-08','11:00 AM','Block C Lab 4',99.00,NULL,1),
('e5','Startup Pitch Arena','Technical','Student founders pitch ideas to mentors and an expert jury.','2026-09-14','2:00 PM','Einstein Hall',49.00,NULL,1),
('e6','Open Mic Evening','Cultural','Poetry, comedy, storytelling and acoustic performances.','2026-09-19','5:30 PM','Square One',79.00,NULL,1);
