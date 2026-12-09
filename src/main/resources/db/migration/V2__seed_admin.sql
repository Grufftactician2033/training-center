-- Начален администратор. Парола: admin123 (сменете я след първия вход)
-- Паролата е записана като BCrypt хеш, а не като обикновен текст.
INSERT INTO users (username, password_hash, full_name, email, role)
VALUES ('admin', '$2a$10$XS6a51F4W0z02LL1SRw30ebZzT7Ci/GV1MJm9nQee85vK/yOTcaRi',
        'Администратор', 'admin@trainingcenter.local', 'ADMIN');