INSERT IGNORE INTO payment_transaction(transaction_no,student_id,order_id,order_no,type,amount,channel,created_at)
SELECT CONCAT('PAY-',order_no),student_id,id,order_no,'PAYMENT',amount,'SIMULATED',paid_at
FROM enrollment_order WHERE paid_at IS NOT NULL;

INSERT IGNORE INTO payment_transaction(transaction_no,student_id,order_id,order_no,type,amount,channel,created_at)
SELECT CONCAT('REF-',order_no),student_id,id,order_no,'REFUND',amount,'SIMULATED',refunded_at
FROM enrollment_order WHERE refunded_at IS NOT NULL;
