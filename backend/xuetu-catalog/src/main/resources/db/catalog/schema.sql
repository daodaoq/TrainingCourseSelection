CREATE TABLE IF NOT EXISTS course (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(100) NOT NULL,
  category VARCHAR(50) NOT NULL,
  level VARCHAR(30) NOT NULL,
  summary VARCHAR(255) NOT NULL,
  description TEXT NOT NULL,
  audience VARCHAR(255) NOT NULL,
  syllabus TEXT NOT NULL,
  hours INT NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  icon VARCHAR(30) NOT NULL,
  color VARCHAR(30) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS training_class (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  course_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  instructor VARCHAR(60) NOT NULL,
  location VARCHAR(100) NOT NULL,
  format VARCHAR(30) NOT NULL,
  schedule VARCHAR(100) NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  capacity INT NOT NULL,
  taken INT NOT NULL DEFAULT 0,
  CHECK (taken >= 0 AND taken <= capacity),
  FOREIGN KEY (course_id) REFERENCES course(id),
  INDEX idx_class_course_date(course_id, start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
