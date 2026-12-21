CREATE TABLE IF NOT EXISTS class_waitlist (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, class_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL, offered_at DATETIME NULL, expires_at DATETIME NULL, order_id BIGINT NULL,
  created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
  FOREIGN KEY(student_id) REFERENCES student(id), FOREIGN KEY(class_id) REFERENCES training_class(id),
  FOREIGN KEY(order_id) REFERENCES enrollment_order(id),
  INDEX idx_waitlist_class(class_id,status,created_at,id), INDEX idx_waitlist_student(student_id,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
