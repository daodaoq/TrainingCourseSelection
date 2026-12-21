CREATE TABLE IF NOT EXISTS coupon_campaign (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(120) NOT NULL, description VARCHAR(500) NOT NULL,
 discount_type VARCHAR(20) NOT NULL, discount_value DECIMAL(10,2) NOT NULL, min_spend DECIMAL(10,2) NOT NULL,
 course_id BIGINT NULL, total_stock INT NOT NULL, claimed_count INT NOT NULL DEFAULT 0, status VARCHAR(20) NOT NULL,
 start_at DATETIME NOT NULL, end_at DATETIME NOT NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
 FOREIGN KEY(course_id) REFERENCES course(id), CHECK(claimed_count >= 0 AND claimed_count <= total_stock)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS student_coupon (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, campaign_id BIGINT NOT NULL, title VARCHAR(120) NOT NULL,
 discount_type VARCHAR(20) NOT NULL, discount_value DECIMAL(10,2) NOT NULL, min_spend DECIMAL(10,2) NOT NULL,
 course_id BIGINT NULL, status VARCHAR(20) NOT NULL, order_id BIGINT NULL, claimed_at DATETIME NOT NULL, expires_at DATETIME NOT NULL,
 FOREIGN KEY(student_id) REFERENCES student(id), FOREIGN KEY(campaign_id) REFERENCES coupon_campaign(id), FOREIGN KEY(course_id) REFERENCES course(id),
 UNIQUE KEY uq_coupon_claim(student_id,campaign_id), INDEX idx_coupon_student(student_id,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_discount (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL UNIQUE, student_coupon_id BIGINT NOT NULL,
 original_amount DECIMAL(10,2) NOT NULL, discount_amount DECIMAL(10,2) NOT NULL, payable_amount DECIMAL(10,2) NOT NULL,
 created_at DATETIME NOT NULL, FOREIGN KEY(order_id) REFERENCES enrollment_order(id), FOREIGN KEY(student_coupon_id) REFERENCES student_coupon(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
