-- Skema e databazës (H2). Ekzekutohet automatikisht nga serveri; IF NOT EXISTS e bën të përsëritshme.

CREATE TABLE IF NOT EXISTS users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(40)  NOT NULL UNIQUE,
    full_name     VARCHAR(100) NOT NULL,
    index_no      VARCHAR(20)  UNIQUE,              -- vetëm për studentët
    password_hash VARCHAR(200) NOT NULL,            -- PBKDF2, kurrë fjalëkalimi i hapur
    role          VARCHAR(10)  NOT NULL CHECK (role IN ('ADMIN', 'STUDENT'))
);

CREATE TABLE IF NOT EXISTS terms (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name      VARCHAR(100) NOT NULL UNIQUE,
    reg_open  TIMESTAMP(0) NOT NULL,
    reg_close TIMESTAMP(0) NOT NULL,
    status    VARCHAR(12)  NOT NULL CHECK (status IN ('PLANIFIKUAR', 'HAPUR', 'MBYLLUR')),
    CHECK (reg_open < reg_close)
);

CREATE TABLE IF NOT EXISTS exams (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    term_id    BIGINT       NOT NULL REFERENCES terms(id),
    subject    VARCHAR(100) NOT NULL,
    professor  VARCHAR(100) NOT NULL,
    room       VARCHAR(40)  NOT NULL,
    start_time TIMESTAMP(0) NOT NULL,
    end_time   TIMESTAMP(0) NOT NULL,
    capacity   INT          NOT NULL CHECK (capacity > 0),
    registered INT          DEFAULT 0 NOT NULL,
    -- Mbrojtja e fundit: databaza vetë nuk lejon më shumë regjistrime se vende.
    CHECK (registered BETWEEN 0 AND capacity),
    CHECK (start_time < end_time)
);

CREATE TABLE IF NOT EXISTS registrations (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    exam_id       BIGINT       NOT NULL REFERENCES exams(id),
    student_id    BIGINT       NOT NULL REFERENCES users(id),
    registered_at TIMESTAMP(3) NOT NULL,
    -- Regjistrimi i dyfishtë është i pamundur edhe në nivel databaze.
    CONSTRAINT uq_registration UNIQUE (exam_id, student_id)
);

CREATE TABLE IF NOT EXISTS audit_log (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    created_at TIMESTAMP(3) NOT NULL,
    username   VARCHAR(40)  NOT NULL,
    action     VARCHAR(40)  NOT NULL,
    details    VARCHAR(300) NOT NULL
);
