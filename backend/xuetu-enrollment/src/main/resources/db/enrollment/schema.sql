CREATE TABLE IF NOT EXISTS enrollment_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(40) NOT NULL UNIQUE,
  student_id BIGINT NOT NULL,
  class_id BIGINT NOT NULL,
  course_id BIGINT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME NOT NULL,
  paid_at DATETIME,
  refunded_at DATETIME,
  FOREIGN KEY (student_id) REFERENCES student(id),
  FOREIGN KEY (class_id) REFERENCES training_class(id),
  FOREIGN KEY (course_id) REFERENCES course(id),
  INDEX idx_order_student_course(student_id, course_id, status),
  INDEX idx_order_status_created(status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_event (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  event_type VARCHAR(30) NOT NULL,
  description VARCHAR(255) NOT NULL,
  created_at DATETIME NOT NULL,
  FOREIGN KEY (order_id) REFERENCES enrollment_order(id),
  INDEX idx_event_order(order_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
