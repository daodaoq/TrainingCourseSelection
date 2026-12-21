CREATE TABLE IF NOT EXISTS exam_question (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, course_id BIGINT NOT NULL, question_type VARCHAR(20) NOT NULL,
 prompt TEXT NOT NULL, options_json TEXT NOT NULL, answer_json TEXT NOT NULL, explanation TEXT NOT NULL,
 difficulty VARCHAR(20) NOT NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
 FOREIGN KEY(course_id) REFERENCES course(id), INDEX idx_question_course(course_id,question_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS exam_paper (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, class_id BIGINT NOT NULL, title VARCHAR(160) NOT NULL, instructions TEXT NOT NULL,
 duration_minutes INT NOT NULL, pass_score INT NOT NULL, total_score INT NOT NULL, max_attempts INT NOT NULL, is_required BOOLEAN NOT NULL,
 status VARCHAR(20) NOT NULL, start_at DATETIME NOT NULL, end_at DATETIME NOT NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
 FOREIGN KEY(class_id) REFERENCES training_class(id), INDEX idx_paper_class(class_id,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS exam_paper_item (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, paper_id BIGINT NOT NULL, question_id BIGINT NOT NULL, sort_order INT NOT NULL, points INT NOT NULL,
 question_type VARCHAR(20) NOT NULL, prompt TEXT NOT NULL, options_json TEXT NOT NULL, answer_json TEXT NOT NULL, explanation TEXT NOT NULL,
 FOREIGN KEY(paper_id) REFERENCES exam_paper(id), FOREIGN KEY(question_id) REFERENCES exam_question(id),
 UNIQUE KEY uq_paper_question(paper_id,question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS exam_attempt (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, paper_id BIGINT NOT NULL, student_id BIGINT NOT NULL, record_id BIGINT NOT NULL,
 attempt_no INT NOT NULL, status VARCHAR(20) NOT NULL, started_at DATETIME NOT NULL, deadline_at DATETIME NOT NULL,
 submitted_at DATETIME NULL, score INT NULL, passed BOOLEAN NULL,
 FOREIGN KEY(paper_id) REFERENCES exam_paper(id), FOREIGN KEY(student_id) REFERENCES student(id), FOREIGN KEY(record_id) REFERENCES learning_record(id),
 UNIQUE KEY uq_exam_attempt(paper_id,student_id,attempt_no), INDEX idx_attempt_student(student_id,status), INDEX idx_attempt_status_deadline(status,deadline_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS exam_answer (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, attempt_id BIGINT NOT NULL, item_id BIGINT NOT NULL, selected_json TEXT NOT NULL,
 correct BOOLEAN NOT NULL, awarded_points INT NOT NULL,
 FOREIGN KEY(attempt_id) REFERENCES exam_attempt(id), FOREIGN KEY(item_id) REFERENCES exam_paper_item(id),
 UNIQUE KEY uq_attempt_item(attempt_id,item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
