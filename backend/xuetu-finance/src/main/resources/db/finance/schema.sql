CREATE TABLE IF NOT EXISTS payment_transaction (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, transaction_no VARCHAR(80) NOT NULL UNIQUE,
 student_id BIGINT NOT NULL, order_id BIGINT NOT NULL, order_no VARCHAR(40) NOT NULL,
 type VARCHAR(20) NOT NULL, amount DECIMAL(10,2) NOT NULL, channel VARCHAR(30) NOT NULL, created_at DATETIME NOT NULL,
 UNIQUE KEY uq_order_transaction(order_id,type), FOREIGN KEY(student_id) REFERENCES student(id), FOREIGN KEY(order_id) REFERENCES enrollment_order(id),
 INDEX idx_transaction_student(student_id,created_at), INDEX idx_transaction_created(created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS invoice_request (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL UNIQUE, student_id BIGINT NOT NULL, invoice_title VARCHAR(180) NOT NULL,
 tax_no VARCHAR(40) NULL, email VARCHAR(120) NOT NULL, title_type VARCHAR(20) NOT NULL, amount DECIMAL(10,2) NOT NULL,
 status VARCHAR(20) NOT NULL, invoice_no VARCHAR(60) NULL UNIQUE, admin_note VARCHAR(500) NULL,
 applied_at DATETIME NOT NULL, handled_at DATETIME NULL, handler_id BIGINT NULL,
 FOREIGN KEY(order_id) REFERENCES enrollment_order(id), FOREIGN KEY(student_id) REFERENCES student(id),
 INDEX idx_invoice_status(status,applied_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS invoice_event (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, invoice_id BIGINT NOT NULL, actor_id BIGINT NOT NULL,
 type VARCHAR(20) NOT NULL, description VARCHAR(600) NOT NULL, created_at DATETIME NOT NULL,
 FOREIGN KEY(invoice_id) REFERENCES invoice_request(id), INDEX idx_invoice_event(invoice_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
