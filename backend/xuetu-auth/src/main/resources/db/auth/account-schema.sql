CREATE TABLE IF NOT EXISTS student_account_setting (
 student_id BIGINT PRIMARY KEY, enabled BOOLEAN NOT NULL DEFAULT TRUE, session_version INT NOT NULL DEFAULT 0,
 bio VARCHAR(500) NULL, learning_goal VARCHAR(300) NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, last_login_at DATETIME NULL,
 FOREIGN KEY(student_id) REFERENCES student(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
