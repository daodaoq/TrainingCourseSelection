INSERT IGNORE INTO student_notification(id,student_id,type,title,content,link,created_at) VALUES
(1,1,'WELCOME','欢迎来到学途无忧','你可以在学员门户查找课程、提交作业并使用 AI 助手。','/',NOW()),
(2,1,'ORDER','Java 周末实战班报名成功','请留意开班计划与后续教学安排。','/orders',DATE_SUB(NOW(),INTERVAL 2 DAY));
INSERT IGNORE INTO course_favorite(id,student_id,course_id,created_at) VALUES (1,1,2,NOW());
INSERT IGNORE INTO service_ticket(id,student_id,order_id,title,category,priority,status,assigned_to,created_at,updated_at) VALUES
(1,1,2,'Java 周末班上课地点咨询','课程咨询','NORMAL','IN_PROGRESS',99,DATE_SUB(NOW(),INTERVAL 1 DAY),NOW());
INSERT IGNORE INTO ticket_message(id,ticket_id,sender_id,sender_role,content,created_at) VALUES
(1,1,1,'STUDENT','请问周末 Java 班在哪里上课，需要提前准备电脑吗？',DATE_SUB(NOW(),INTERVAL 1 DAY)),
(2,1,99,'ADMIN','教学楼 A302，建议携带个人笔记本电脑，教务老师会提供环境安装指南。',NOW());
