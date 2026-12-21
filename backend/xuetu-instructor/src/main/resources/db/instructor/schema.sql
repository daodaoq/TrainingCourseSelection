CREATE TABLE IF NOT EXISTS instructor_profile (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    account_id BIGINT NOT NULL UNIQUE,
    display_name VARCHAR(60) NOT NULL,
    specialty VARCHAR(100) NOT NULL,
    bio VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    FOREIGN KEY (account_id) REFERENCES student(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS instructor_class (
    class_id BIGINT PRIMARY KEY,
    instructor_id BIGINT NULL,
    assigned_at DATETIME NOT NULL,
    FOREIGN KEY (class_id) REFERENCES training_class(id) ON DELETE CASCADE,
    FOREIGN KEY (instructor_id) REFERENCES instructor_profile(id),
    INDEX idx_instructor_class(instructor_id, assigned_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
