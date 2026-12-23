CREATE TABLE IF NOT EXISTS learning_warning (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    student_name VARCHAR(60) NOT NULL,
    record_id BIGINT NOT NULL,
    class_id BIGINT NOT NULL,
    course_title VARCHAR(100) NOT NULL,
    class_name VARCHAR(100) NOT NULL,
    warning_type VARCHAR(30) NOT NULL,
    target_id BIGINT NOT NULL,
    severity VARCHAR(20) NOT NULL,
    detail VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL,
    first_seen_at DATETIME NOT NULL,
    last_seen_at DATETIME NOT NULL,
    resolved_at DATETIME,
    handled_by BIGINT,
    handled_at DATETIME,
    follow_up VARCHAR(500),
    UNIQUE KEY uq_warning_source (record_id, class_id, warning_type, target_id),
    INDEX idx_warning_student (student_id, status),
    INDEX idx_warning_class (class_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS learning_warning_scan (
    id INT PRIMARY KEY
);
INSERT IGNORE INTO learning_warning_scan (id) VALUES (1);
