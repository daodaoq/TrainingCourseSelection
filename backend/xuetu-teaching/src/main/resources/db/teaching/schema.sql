CREATE TABLE IF NOT EXISTS teaching_lesson (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, class_id BIGINT NOT NULL, title VARCHAR(160) NOT NULL,
 objective VARCHAR(500) NOT NULL, content TEXT NOT NULL, start_at DATETIME NOT NULL, end_at DATETIME NOT NULL, sort_order INT NOT NULL,
 FOREIGN KEY(class_id) REFERENCES training_class(id), INDEX idx_lesson_class(class_id,sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS lesson_completion (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, lesson_id BIGINT NOT NULL, student_id BIGINT NOT NULL, completed_at DATETIME NOT NULL,
 UNIQUE KEY uq_lesson_student(lesson_id,student_id), FOREIGN KEY(lesson_id) REFERENCES teaching_lesson(id), FOREIGN KEY(student_id) REFERENCES student(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS teaching_assignment (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, class_id BIGINT NOT NULL, title VARCHAR(160) NOT NULL, instructions TEXT NOT NULL,
 deadline DATETIME NOT NULL, max_score INT NOT NULL, created_at DATETIME NOT NULL,
 FOREIGN KEY(class_id) REFERENCES training_class(id), INDEX idx_assignment_class(class_id,deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS assignment_submission (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, assignment_id BIGINT NOT NULL, student_id BIGINT NOT NULL, content TEXT NOT NULL,
 status VARCHAR(20) NOT NULL, score INT NULL, feedback VARCHAR(2000) NULL, submitted_at DATETIME NOT NULL, graded_at DATETIME NULL, grader_id BIGINT NULL,
 UNIQUE KEY uq_assignment_student(assignment_id,student_id), FOREIGN KEY(assignment_id) REFERENCES teaching_assignment(id), FOREIGN KEY(student_id) REFERENCES student(id),
 INDEX idx_submission_status(status,submitted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS learning_certificate (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, record_id BIGINT NOT NULL UNIQUE, student_id BIGINT NOT NULL, course_id BIGINT NOT NULL,
 code VARCHAR(50) NOT NULL UNIQUE, student_name VARCHAR(60) NOT NULL, course_title VARCHAR(100) NOT NULL, hours INT NOT NULL,
 issued_at DATETIME NOT NULL, FOREIGN KEY(record_id) REFERENCES learning_record(id), FOREIGN KEY(student_id) REFERENCES student(id), FOREIGN KEY(course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
