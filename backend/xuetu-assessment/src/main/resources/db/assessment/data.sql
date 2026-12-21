INSERT IGNORE INTO exam_question(id,course_id,question_type,prompt,options_json,answer_json,explanation,difficulty,created_at,updated_at) VALUES
(1,3,'SINGLE','在生成式 AI 提示词中，哪种做法更有助于得到准确结果？','[{"key":"A","text":"只输入一个词"},{"key":"B","text":"明确任务、上下文和输出要求"},{"key":"C","text":"不提供任何约束"},{"key":"D","text":"直接复制敏感数据"}]','["B"]','清晰的任务目标、上下文和输出格式可以降低歧义。','EASY',NOW(),NOW()),
(2,3,'MULTIPLE','使用 AI 办公工具时需要注意哪些原则？','[{"key":"A","text":"核对生成内容"},{"key":"B","text":"保护个人隐私"},{"key":"C","text":"未经检查直接提交"},{"key":"D","text":"保留人工复核过程"}]','["A","B","D"]','AI 输出需经过事实核查，避免上传敏感数据，并进行人工复核。','MEDIUM',NOW(),NOW()),
(3,3,'JUDGMENT','AI 生成的所有内容都一定准确，不需要人工核验。','[{"key":"A","text":"正确"},{"key":"B","text":"错误"}]','["B"]','模型可能生成不准确内容，因此事实核验非常必要。','EASY',NOW(),NOW()),
(4,3,'SINGLE','使用 AI 处理电子表格时，首先应该做什么？','[{"key":"A","text":"直接删除所有空值"},{"key":"B","text":"明确分析目标并检查数据格式"},{"key":"C","text":"随机修改数据"},{"key":"D","text":"忽略数据来源"}]','["B"]','清晰的目标和数据质量检查是分析工作的基础。','MEDIUM',NOW(),NOW()),
(5,1,'SINGLE','Spring Boot 中用于定义 REST 控制器的注解是什么？','[{"key":"A","text":"@RestController"},{"key":"B","text":"@TableName"},{"key":"C","text":"@Id"},{"key":"D","text":"@Transactional"}]','["A"]','@RestController 结合 Controller 与 ResponseBody，用于 REST API。','EASY',NOW(),NOW()),
(6,1,'MULTIPLE','以下哪些属于良好的分层开发实践？','[{"key":"A","text":"请求参数校验"},{"key":"B","text":"业务逻辑封装在服务层"},{"key":"C","text":"在前端直接执行 SQL"},{"key":"D","text":"使用事务确保订单一致性"}]','["A","B","D"]','业务分层有助于职责分离、接口复用和数据一致性。','MEDIUM',NOW(),NOW());

INSERT IGNORE INTO exam_paper(id,class_id,title,instructions,duration_minutes,pass_score,total_score,max_attempts,is_required,status,start_at,end_at,created_at,updated_at) VALUES
(1,107,'AI 智能办公阶段测验','本次练习共四题，请独立完成并根据结果复习。',20,60,100,3,TRUE,'PUBLISHED',DATE_SUB(NOW(),INTERVAL 2 DAY),DATE_ADD(NOW(),INTERVAL 10 DAY),NOW(),NOW());

INSERT IGNORE INTO exam_paper_item(id,paper_id,question_id,sort_order,points,question_type,prompt,options_json,answer_json,explanation) VALUES
(1,1,1,1,25,'SINGLE','在生成式 AI 提示词中，哪种做法更有助于得到准确结果？','[{"key":"A","text":"只输入一个词"},{"key":"B","text":"明确任务、上下文和输出要求"},{"key":"C","text":"不提供任何约束"},{"key":"D","text":"直接复制敏感数据"}]','["B"]','清晰的任务目标、上下文和输出格式可以降低歧义。'),
(2,1,2,2,25,'MULTIPLE','使用 AI 办公工具时需要注意哪些原则？','[{"key":"A","text":"核对生成内容"},{"key":"B","text":"保护个人隐私"},{"key":"C","text":"未经检查直接提交"},{"key":"D","text":"保留人工复核过程"}]','["A","B","D"]','AI 输出需经过事实核查，避免上传敏感数据，并进行人工复核。'),
(3,1,3,3,25,'JUDGMENT','AI 生成的所有内容都一定准确，不需要人工核验。','[{"key":"A","text":"正确"},{"key":"B","text":"错误"}]','["B"]','模型可能生成不准确内容，因此事实核验非常必要。'),
(4,1,4,4,25,'SINGLE','使用 AI 处理电子表格时，首先应该做什么？','[{"key":"A","text":"直接删除所有空值"},{"key":"B","text":"明确分析目标并检查数据格式"},{"key":"C","text":"随机修改数据"},{"key":"D","text":"忽略数据来源"}]','["B"]','清晰的目标和数据质量检查是分析工作的基础。');
