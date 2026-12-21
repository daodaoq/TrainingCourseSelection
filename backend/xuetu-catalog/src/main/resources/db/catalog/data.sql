INSERT IGNORE INTO course (id,title,category,level,summary,description,audience,syllabus,hours,price,icon,color) VALUES
(1,'Java 全栈开发实战','信息技术','进阶','掌握企业级应用开发，从 Java 到 Spring Boot 与前端联调。','围绕真实企业项目讲解 Java 编程、Spring Boot、数据库设计、接口开发与项目部署，完成独立项目作品。','具备基础编程知识、计划从事后端或全栈开发的学员','Java 面向对象|MySQL 与 ORM|Spring Boot REST API|前端联调|Docker 部署',96,3980,'code','blue'),
(2,'Python 数据分析与可视化','信息技术','入门','用 Python 处理数据、制作图表，完成业务分析报告。','从语法基础到 Pandas、数据清洗、统计分析和可视化，结合招聘、经营分析等实战案例。','零基础学员、运营、财务及数据分析岗位转型者','Python 基础|Pandas 数据处理|统计分析|Matplotlib 可视化|实战报告',64,2680,'chart','green'),
(3,'AI 智能办公与效率提升','数字技能','入门','学习生成式 AI、提示词技巧与办公自动化。','面向日常职场场景，使用 AI 完成文案、表格、演示文稿及资料总结，建立安全高效的工作流。','职场新人、行政、人事、运营及对 AI 感兴趣的学习者','AI 基础|提示词设计|AI 文档写作|表格分析|自动化工作流',32,1280,'sparkles','purple'),
(4,'新媒体运营与短视频实战','职业技能','入门','从内容策划到短视频剪辑与账号数据复盘。','学习平台内容机制、选题脚本、拍摄剪辑、账号运营和数据分析，独立完成作品。','新媒体运营、创业者、希望进入内容行业的学员','平台定位|内容策划|拍摄与剪辑|数据复盘|账号运营',48,1980,'video','orange'),
(5,'UI/UX 设计基础与项目','设计创意','进阶','理解用户体验，掌握界面设计和交互原型。','以 Figma 为工具，覆盖用户研究、信息架构、设计系统、原型制作与作品集。','设计转型学员、产品经理、前端开发者','用户研究|信息架构|视觉与组件|交互原型|设计作品集',72,3280,'palette','pink'),
(6,'企业财务与 Excel 实务','职业技能','入门','提升报表分析、成本核算和职场 Excel 能力。','学习财务基础、电子表格函数、数据透视表及经营分析报表。','财务助理、行政、企业管理与零基础学习者','财务基础|函数实战|透视表|成本分析|经营报表',40,1680,'calculator','teal'),
(7,'云计算与容器运维','信息技术','进阶','深入 Linux、容器、部署以及云平台运维。','通过项目学习 Linux 网络、Docker、镜像编排、CI/CD、监控与故障定位。','有计算机基础、计划从事运维或 DevOps 的学员','Linux|网络与安全|Docker|Compose|CI/CD 与监控',80,3580,'cloud','blue'),
(8,'商务英语沟通训练','通用能力','入门','练习面试、邮件、会议等常见职场语言场景。','通过情景化课堂练习提升英语表达和职场沟通能力，完成个人汇报项目。','职场新人、跨境业务及希望提升英语的学员','商务邮件|电话与会议|面试沟通|演示汇报|情景实训',36,1580,'languages','green');

INSERT IGNORE INTO training_class (id,course_id,name,instructor,location,format,schedule,start_date,end_date,capacity,taken) VALUES
(101,1,'Java · 周末实战班','赵老师','教学楼 A302','线下','周六、周日 09:00–12:00',DATE_ADD(CURRENT_DATE,INTERVAL 9 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 100 DAY),24,1),
(102,1,'Java · 晚间提升班','周老师','在线直播教室','线上','周二、周四 19:00–21:30',DATE_ADD(CURRENT_DATE,INTERVAL 21 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 125 DAY),30,0),
(103,2,'Python · 周末基础班','张老师','教学楼 B205','线下','周六、周日 14:00–17:00',DATE_ADD(CURRENT_DATE,INTERVAL 14 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 76 DAY),20,0),
(104,2,'Python · 晚间数据班','何老师','在线直播教室','线上','周一、周三 19:00–21:00',DATE_ADD(CURRENT_DATE,INTERVAL 24 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 100 DAY),30,0),
(105,3,'AI 办公 · 周末训练营','王老师','教学楼 B301','线下','周六 09:00–16:00',DATE_ADD(CURRENT_DATE,INTERVAL 7 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 42 DAY),20,0),
(106,3,'AI 办公 · 线上进阶班','王老师','在线直播教室','线上','周二、周四 20:00–22:00',DATE_ADD(CURRENT_DATE,INTERVAL 18 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 60 DAY),35,0),
(107,3,'AI 办公 · 本期训练营','王老师','在线直播教室','线上','周三 19:00–21:00',DATE_SUB(CURRENT_DATE,INTERVAL 20 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 15 DAY),35,1),
(108,4,'新媒体 · 创作实战班','陈老师','创意工作室 C101','线下','周六 09:00–16:00',DATE_ADD(CURRENT_DATE,INTERVAL 12 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 61 DAY),16,0),
(109,5,'UI 设计 · 项目进阶班','刘老师','设计工作室 C203','线下','周六、周日 14:00–17:00',DATE_ADD(CURRENT_DATE,INTERVAL 15 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 99 DAY),18,1),
(110,5,'UI 设计 · 线上工作坊','刘老师','在线直播教室','线上','周二、周四 19:00–21:30',DATE_ADD(CURRENT_DATE,INTERVAL 35 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 125 DAY),24,0),
(111,6,'财务 Excel · 职场周末班','黄老师','教学楼 A205','线下','周六 09:00–12:00',DATE_ADD(CURRENT_DATE,INTERVAL 5 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 54 DAY),24,0),
(112,7,'云计算 · 容器运维班','郭老师','在线直播教室','线上','周一、周三 19:00–22:00',DATE_ADD(CURRENT_DATE,INTERVAL 28 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 125 DAY),25,0),
(113,8,'商务英语 · 沟通训练营','李老师','教学楼 B101','线下','周日 14:00–17:00',DATE_ADD(CURRENT_DATE,INTERVAL 17 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 102 DAY),18,0),
(114,4,'新媒体 · 精品小班','陈老师','创意工作室 C101','线下','周日 09:00–16:00',DATE_ADD(CURRENT_DATE,INTERVAL 26 DAY),DATE_ADD(CURRENT_DATE,INTERVAL 75 DAY),1,1);
