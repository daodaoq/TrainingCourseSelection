CREATE TABLE IF NOT EXISTS study_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    goal VARCHAR(500) NOT NULL,
    level VARCHAR(20) NOT NULL,
    weekly_hours INT NOT NULL,
    rationale TEXT NOT NULL,
    mode VARCHAR(20) NOT NULL,
    created_at DATETIME NOT NULL,
    INDEX idx_plan_student (student_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS study_plan_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    plan_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    course_title VARCHAR(100) NOT NULL,
    course_level VARCHAR(30) NOT NULL,
    class_id BIGINT,
    class_name VARCHAR(100),
    start_date DATE,
    remaining_hours INT NOT NULL,
    estimated_weeks INT NOT NULL,
    sequence_no INT NOT NULL,
    objective VARCHAR(500) NOT NULL,
    syllabus TEXT NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (plan_id) REFERENCES study_plan(id) ON DELETE CASCADE,
    INDEX idx_plan_item (plan_id, sequence_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
