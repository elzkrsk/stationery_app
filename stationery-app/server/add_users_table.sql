-- Добавление таблицы пользователей к существующей схеме stationery_store
USE stationery_store;

CREATE TABLE IF NOT EXISTS `users` (
    `user_id`    INT          NOT NULL AUTO_INCREMENT,
    `username`   VARCHAR(50)  NOT NULL UNIQUE,
    `password`   VARCHAR(255) NOT NULL,   -- хранится SHA-256 хеш
    `full_name`  VARCHAR(150) NOT NULL,
    `role`       ENUM('ADMIN','EMPLOYEE','GUEST') NOT NULL DEFAULT 'EMPLOYEE',
    `active`     TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Пароль admin123 → SHA-256
INSERT INTO `users` (`username`, `password`, `full_name`, `role`) VALUES
('admin',    SHA2('admin123', 256),    'Администратор',      'ADMIN'),
('employee1',SHA2('emp123',   256),    'Иван Продавцов',     'EMPLOYEE'),
('guest',    SHA2('guest',    256),    'Гость',              'GUEST');
