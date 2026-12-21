CREATE TABLE IF NOT EXISTS student_notification (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, type VARCHAR(40) NOT NULL,
  title VARCHAR(160) NOT NULL, content VARCHAR(1000) NOT NULL, link VARCHAR(160) NOT NULL,
  read_at DATETIME NULL, created_at DATETIME NOT NULL,
  INDEX idx_notification_student(student_id,read_at,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS course_favorite (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, course_id BIGINT NOT NULL, created_at DATETIME NOT NULL,
  UNIQUE KEY uq_favorite_student_course(student_id,course_id),
  FOREIGN KEY(student_id) REFERENCES student(id), FOREIGN KEY(course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS service_ticket (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, order_id BIGINT NULL,
  title VARCHAR(160) NOT NULL, category VARCHAR(40) NOT NULL, priority VARCHAR(20) NOT NULL,
  status VARCHAR(20) NOT NULL, assigned_to BIGINT NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
  FOREIGN KEY(student_id) REFERENCES student(id), FOREIGN KEY(order_id) REFERENCES enrollment_order(id),
  INDEX idx_ticket_student(student_id,status), INDEX idx_ticket_status(status,updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ticket_message (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, ticket_id BIGINT NOT NULL, sender_id BIGINT NOT NULL, sender_role VARCHAR(20) NOT NULL,
  content TEXT NOT NULL, created_at DATETIME NOT NULL,
  FOREIGN KEY(ticket_id) REFERENCES service_ticket(id), FOREIGN KEY(sender_id) REFERENCES student(id),
  INDEX idx_ticket_message(ticket_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS notification_dispatch (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  type VARCHAR(40) NOT NULL,
  title VARCHAR(160) NOT NULL,
  content VARCHAR(1000) NOT NULL,
  link VARCHAR(160) NOT NULL,
  created_at DATETIME NOT NULL,
  delivered_at DATETIME NULL,
  INDEX idx_notification_dispatch(delivered_at,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

