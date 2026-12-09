-- Етап 2: начална схема на базата данни "Учебен център"

-- Потребители на системата (всички роли в една таблица)
CREATE TABLE users (
                       id            BIGSERIAL PRIMARY KEY,
                       username      VARCHAR(50)  NOT NULL UNIQUE,
                       password_hash VARCHAR(100) NOT NULL,
                       full_name     VARCHAR(100) NOT NULL,
                       email         VARCHAR(100) NOT NULL UNIQUE,
                       phone         VARCHAR(20),
                       role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'ORGANIZER', 'LECTURER', 'STUDENT')),
                       enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
                       created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Дисциплини, които преподавателите изучават / преподават
CREATE TABLE disciplines (
                             id   BIGSERIAL PRIMARY KEY,
                             name VARCHAR(100) NOT NULL UNIQUE
);

-- Връзка много-към-много: преподавател <-> дисциплина
CREATE TABLE lecturer_disciplines (
                                      lecturer_id   BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                      discipline_id BIGINT NOT NULL REFERENCES disciplines (id) ON DELETE CASCADE,
                                      PRIMARY KEY (lecturer_id, discipline_id)
);

-- Курсове
CREATE TABLE courses (
                         id          BIGSERIAL PRIMARY KEY,
                         name        VARCHAR(100)   NOT NULL,
                         level       VARCHAR(20)    NOT NULL CHECK (level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
                         hours       INTEGER        NOT NULL CHECK (hours > 0),
                         price       NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
                         description VARCHAR(1000)
);

-- Зали
CREATE TABLE rooms (
                       id       BIGSERIAL PRIMARY KEY,
                       name     VARCHAR(50) NOT NULL UNIQUE,
                       capacity INTEGER     NOT NULL CHECK (capacity > 0)
);

-- Учебни групи
CREATE TABLE study_groups (
                              id           BIGSERIAL PRIMARY KEY,
                              name         VARCHAR(100) NOT NULL,
                              course_id    BIGINT       NOT NULL REFERENCES courses (id),
                              lecturer_id  BIGINT       NOT NULL REFERENCES users (id),
                              room_id      BIGINT       NOT NULL REFERENCES rooms (id),
                              start_date   DATE         NOT NULL,
                              end_date     DATE         NOT NULL,
                              max_students INTEGER      NOT NULL CHECK (max_students > 0),
                              status       VARCHAR(20)  NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'ACTIVE', 'COMPLETED')),
                              CHECK (end_date >= start_date)
);

-- Занятия по график
CREATE TABLE class_sessions (
                                id         BIGSERIAL PRIMARY KEY,
                                group_id   BIGINT    NOT NULL REFERENCES study_groups (id) ON DELETE CASCADE,
                                start_time TIMESTAMP NOT NULL,
                                end_time   TIMESTAMP NOT NULL,
                                topic      VARCHAR(200),
                                CHECK (end_time > start_time)
);

-- Записвания на курсисти в групи
CREATE TABLE enrollments (
                             id          BIGSERIAL PRIMARY KEY,
                             student_id  BIGINT      NOT NULL REFERENCES users (id),
                             group_id    BIGINT      NOT NULL REFERENCES study_groups (id),
                             enrolled_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
                             status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED', 'DROPPED')),
                             UNIQUE (student_id, group_id)
);

-- Плащания по записване
CREATE TABLE payments (
                          id            BIGSERIAL PRIMARY KEY,
                          enrollment_id BIGINT         NOT NULL REFERENCES enrollments (id),
                          amount        NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
                          paid_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          note          VARCHAR(200)
);

-- Присъствия: един ред за курсист на занятие
CREATE TABLE attendances (
                             id            BIGSERIAL PRIMARY KEY,
                             session_id    BIGINT  NOT NULL REFERENCES class_sessions (id) ON DELETE CASCADE,
                             enrollment_id BIGINT  NOT NULL REFERENCES enrollments (id),
                             present       BOOLEAN NOT NULL,
                             UNIQUE (session_id, enrollment_id)
);

-- Изпити в група
CREATE TABLE exams (
                       id         BIGSERIAL PRIMARY KEY,
                       group_id   BIGINT       NOT NULL REFERENCES study_groups (id) ON DELETE CASCADE,
                       title      VARCHAR(100) NOT NULL,
                       exam_date  DATE         NOT NULL,
                       max_points INTEGER      NOT NULL CHECK (max_points > 0)
);

-- Резултати от изпити
CREATE TABLE exam_results (
                              id            BIGSERIAL PRIMARY KEY,
                              exam_id       BIGINT        NOT NULL REFERENCES exams (id) ON DELETE CASCADE,
                              enrollment_id BIGINT        NOT NULL REFERENCES enrollments (id),
                              points        NUMERIC(6, 2) NOT NULL CHECK (points >= 0),
                              UNIQUE (exam_id, enrollment_id)
);

-- Удостоверения за завършен курс
CREATE TABLE certificates (
                              id            BIGSERIAL PRIMARY KEY,
                              enrollment_id BIGINT      NOT NULL UNIQUE REFERENCES enrollments (id),
                              number        VARCHAR(30) NOT NULL UNIQUE,
                              issued_at     DATE        NOT NULL
);

-- Известия към потребители
CREATE TABLE notifications (
                               id         BIGSERIAL PRIMARY KEY,
                               user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                               type       VARCHAR(30)  NOT NULL CHECK (type IN ('COURSE_STARTING', 'SCHEDULE_CHANGED', 'PAYMENT_DUE', 'RISK_ALERT')),
                               message    VARCHAR(500) NOT NULL,
                               created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               is_read    BOOLEAN      NOT NULL DEFAULT FALSE
);