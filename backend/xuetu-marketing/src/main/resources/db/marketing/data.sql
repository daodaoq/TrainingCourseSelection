INSERT IGNORE INTO coupon_campaign(id,title,description,discount_type,discount_value,min_spend,course_id,total_stock,claimed_count,status,start_at,end_at,created_at,updated_at) VALUES
(1,'职业技能成长券','全平台培训课程满 1000 元减 200 元','FIXED',200,1000,NULL,100,1,'ACTIVE',DATE_SUB(NOW(),INTERVAL 1 DAY),DATE_ADD(NOW(),INTERVAL 45 DAY),NOW(),NOW()),
(2,'Python 数据技能券','Python 数据分析课程满 1000 元享 10% 优惠','PERCENT',10,1000,2,30,0,'ACTIVE',DATE_SUB(NOW(),INTERVAL 1 DAY),DATE_ADD(NOW(),INTERVAL 30 DAY),NOW(),NOW()),
(3,'AI 办公学习券','AI 智能办公课程专享 100 元优惠','FIXED',100,800,3,25,0,'ACTIVE',DATE_SUB(NOW(),INTERVAL 1 DAY),DATE_ADD(NOW(),INTERVAL 28 DAY),NOW(),NOW());

INSERT IGNORE INTO student_coupon(id,student_id,campaign_id,title,discount_type,discount_value,min_spend,course_id,status,claimed_at,expires_at) VALUES
(1,1,1,'职业技能成长券','FIXED',200,1000,NULL,'AVAILABLE',NOW(),DATE_ADD(NOW(),INTERVAL 45 DAY));
