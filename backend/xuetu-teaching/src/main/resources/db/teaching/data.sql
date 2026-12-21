INSERT IGNORE INTO teaching_lesson(id,class_id,title,objective,content,start_at,end_at,sort_order) VALUES
(1,107,'AI 办公入门与基础工具','理解生成式 AI 的应用与限制','学习大模型基本概念、常用办公场景、信息验证和隐私保护。',DATE_SUB(NOW(),INTERVAL 18 DAY),DATE_SUB(NOW(),INTERVAL 18 DAY)+INTERVAL 2 HOUR,1),
(2,107,'提示词设计和文案生成','设计结构化提示词，完成职场文案任务','课堂练习：角色、目标、上下文、约束和输出格式；完成会议纪要草稿。',DATE_SUB(NOW(),INTERVAL 8 DAY),DATE_SUB(NOW(),INTERVAL 8 DAY)+INTERVAL 2 HOUR,2),
(3,107,'表格分析与自动化工作流','将 AI 用于表格整理、数据洞察和流程自动化','完成课程项目并进行交流展示。',DATE_ADD(NOW(),INTERVAL 5 DAY),DATE_ADD(NOW(),INTERVAL 5 DAY)+INTERVAL 2 HOUR,3),
(4,101,'Java 面向对象基础','掌握类、对象、封装与继承','开发简单的职业培训课程实体，学习异常处理和集合。',DATE_ADD(NOW(),INTERVAL 10 DAY),DATE_ADD(NOW(),INTERVAL 10 DAY)+INTERVAL 3 HOUR,1),
(5,101,'Spring Boot 接口开发','理解 REST API 与分层设计','实现课程查询 API 并用工具测试。',DATE_ADD(NOW(),INTERVAL 24 DAY),DATE_ADD(NOW(),INTERVAL 24 DAY)+INTERVAL 3 HOUR,2);
INSERT IGNORE INTO lesson_completion(id,lesson_id,student_id,completed_at) VALUES (1,1,1,DATE_SUB(NOW(),INTERVAL 17 DAY));
INSERT IGNORE INTO teaching_assignment(id,class_id,title,instructions,deadline,max_score,created_at) VALUES
(1,107,'AI 办公提示词实践','提交一套用于整理会议纪要的提示词，并说明如何保证输出准确性（约 300 字）。',DATE_ADD(NOW(),INTERVAL 7 DAY),100,DATE_SUB(NOW(),INTERVAL 8 DAY)),
(2,101,'课程管理接口设计','设计课程查询接口及响应数据结构，描述实现思路。',DATE_ADD(NOW(),INTERVAL 35 DAY),100,NOW());
