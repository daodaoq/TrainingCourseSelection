# 学途无忧 · 培训课程报名助手

> 当前界面采用职业蓝、暖白中性色和原创 SVG 线稿插画，学员、教务、讲师三端独立布局。

面向职业教育与技能培训的综合实训系统。学员探索课程、报名缴费、参与教学与考试；讲师管理本人授课班级；教务负责培训运营、质量反馈和知识库。系统还提供基于 DeepSeek 的自然语言业务助手，以及使用阿里云 Embedding、Qdrant 和 Elasticsearch 的混合 RAG 知识检索（关键词 + 向量，RRF 排序）。

## 快速启动

在 Windows PowerShell 中进入项目目录，确保 Docker Desktop 已启动：

```powershell
cd E:\intead\4
if (!(Test-Path .env)) { Copy-Item .env.example .env }
docker compose up -d --build
docker compose ps
```

| 入口 | 地址 | 初始演示账号 / 密码 |
| --- | --- | --- |
| 学员门户 | [http://localhost:18088](http://localhost:18088) | student / Xuetu123! |
| 第二学员 | [http://localhost:18088](http://localhost:18088) | student2 / Xuetu123! |
| 教务管理 | [http://localhost:18088/admin](http://localhost:18088/admin) | admin / Admin123! |
| 讲师工作台 | [http://localhost:18088/teacher](http://localhost:18088/teacher) | teacher / Teacher123! |
| 第二讲师 | [http://localhost:18088/teacher](http://localhost:18088/teacher) | teacher_zhao / Teacher123! |

不配置模型密钥也可运行全部核心业务：AI 助手使用本地自然语言规则，Embedding 使用本地文本特征向量，Qdrant 仍保存和检索真实向量。填入 `.env` 中的 `DEEPSEEK_API_KEY`、`DASHSCOPE_API_KEY` 后切换至实际模型。所有交易、发票均为实训模拟。

详细操作、端口和原生中间件部署见 [启动与部署说明](启动与部署说明.md)。

## 技术栈

- Java 17+（Docker JDK 21）、Spring Boot 4.1.4、Spring AI 2.0.4、MyBatis-Plus 3.5.19；Maven Reactor 多模块。
- React 19、TypeScript、Vite、React Router、Lucide、React Markdown；三端独立布局，职业蓝与原创 SVG 线稿插画。
- MySQL 8.4 保存业务数据；Redis 7 保存登录会话、AI 一次性操作卡及对话并发锁；Qdrant 1.12.5 保存知识向量；Elasticsearch 8.15.3 负责课程、知识片段及订单轨迹全文索引；MinIO 保存文件原件；RabbitMQ 4.1 负责事务消息、导入索引和业务通知。
- DeepSeek Chat；阿里云百炼 text-embedding-v3；PDFBox、Apache POI 负责文档解析。

## Maven 子模块

每个子模块拥有独立的 pom.xml 和源码目录，编译产出独立 JAR；通过父 POM 管理版本、依赖与代码格式。仅 xuetu-app 负责 Spring Boot 启动，采用模块化单体部署。

| 子模块 | 核心职责 |
| --- | --- |
| xuetu-common | 公共契约、分页模型、统一错误、请求 ID、健康检查 |
| xuetu-auth | 注册登录、Redis 会话、角色、账号资料、MinIO 头像上传及启停 |
| xuetu-storage | MinIO 私有对象存储、文件元数据、资料库及授权下载 |
| xuetu-resource | 课程、班级与课时资源，草稿/发布/撤回、授权预览下载、访问统计 |
| xuetu-attachment | MinIO 任务附件、作业成果、工单消息附件、按业务鉴权、替换清理及统计 |
| xuetu-messaging | RabbitMQ 持久化队列、事务 Outbox、发布确认、失败重投和事件运营监控 |
| xuetu-search | Elasticsearch 课程检索、知识片段 BM25、订单轨迹索引及故障回退 |
| xuetu-catalog | 课程分类、课程体系、班级与实际学位、课程详情聚合 |
| xuetu-learning | 学习档案、进度及报名变更后的档案维护 |
| xuetu-enrollment | 报名订单、缴费、取消、转班退费申请与审批、订单事件与班级名册 |
| xuetu-waitlist | FIFO 候补、优先报名期限、过期释放与定时任务 |
| xuetu-teaching | 课时、签到、作业提交和评分、证书 |
| xuetu-assessment | 题库、组卷、限时作答、自动判分、考试报告 |
| xuetu-instructor | 讲师账号、班级分配、排课冲突、讲师工作台 |
| xuetu-evaluation | 课程评分、匿名评价、审核管理、讲师回复 |
| xuetu-marketing | 优惠活动、库存领取、优惠试算、占用核销与返还 |
| xuetu-finance | 模拟交易流水、发票审核、汇总统计、CSV 导出 |
| xuetu-support | 收藏、站内通知、咨询工单与回复 |
| xuetu-knowledge | 文件解析、MinIO 原件、RabbitMQ 异步索引、向量与关键词召回及 RRF 重排序 |
| xuetu-planning | 真实课程与学员档案驱动的个性化学习规划、DeepSeek 建议、阶段记录 |
| xuetu-warning | 学习预警检测、定时扫描、通知、角色跟进、自动解除 |
| xuetu-analytics | 日期范围运营报表、转化率、现金流、课程排行与学位、审批和风险统计 |
| xuetu-assistant | Spring AI 学员 55 / 讲师 12 / 教务 14 个角色专属 Tools、可查询工具清单、RAG、会话及角色绑定操作卡、调用审计 |
| xuetu-admin | 教务配置、跨业务统计和查询、后台操作审计 |
| xuetu-portal | 学员工作台跨模块数据聚合 |
| xuetu-app | 启动入口、数据库初始化配置及依赖装配 |

后端各业务包按职责组织，典型结构如下（按模块需要增加 application、job、config、infrastructure 等）：

```text
backend/
  pom.xml
  xuetu-enrollment/
    pom.xml
    src/main/java/cn/xuetu/enrollment/
      controller/
      application/
      dto/
      entity/
      mapper/
      service/
        EnrollmentService.java
        impl/EnrollmentServiceImpl.java
    src/main/resources/db/enrollment/
  xuetu-app/
    pom.xml
    src/main/resources/application.yml
frontend/
  src/modules/
    auth/                  认证与设置
    catalog/ enrollment/   课程与订单
    teaching/ assessment/  教学与考试
    instructor/ evaluation/ 讲师与反馈
    marketing/ finance/    优惠与财务
    support/ knowledge/ assistant/ admin/
  src/shared/              共用组件、API、布局、分页
  src/styles/              按功能拆分的 CSS
scripts/
  smoke-test.ps1
  integration-test.mjs
  final-features-test.mjs
  concurrency-test.mjs
  verify.ps1
compose.yaml
compose.test.yaml
```

## 核心流程

- 培训交易：报名占学位 → 模拟缴费并建立档案 → 学习；未开课可申请转班或模拟退款，教务审批通过后变更订单、学位和账务；取消与超时释放席位。满班时 FIFO 候补，优先资格限时领取。
- 业务附件：讲师上传作业模板，学员提交成果文件及咨询凭证，教务带附件回复工单。自定义文件选择器、角色访问校验及文件完整性校验。
- 课程资源：教务发布课程通用资料，讲师发布本人班级/课时资料；已缴费学员按有效学习档案访问，支持草稿编辑、发布、撤回、文件完整性校验、预览下载和访问人数统计。
- 个性化学习规划与学习预警：依据实际课程及档案形成可执行的学习阶段，定时检测进度、作业和考核风险，讲师/教务跟进。
- 运营数据分析：按日期聚合报名转化、模拟收支、课程与班级、审批与预警状态。
- 教学考核：教务分配讲师；讲师配置课时和作业，校验排课冲突；学员签到、提交作业、参加考试；达成结业条件后领取证书。
- 培训质量：符合学习资格后评价真实课程，教务审核公开，讲师回复，评分均值和分布实时统计；匿名评价隐藏公开身份。
- 运营服务：优惠券活动、个人券包、实付金额试算、缴费退款流水、发票申请及审核、咨询工单与站内通知。
- AI 业务助手：实时数据通过三套角色专属 Tool 获取。学员办理报名、候补等；讲师只操作本人班级作业和资源；教务查询经营、发布试卷、分配讲师及管理资源。修改业务需生成账号与角色绑定、限时、一次性的 Redis 操作卡，确认后二次校验权限并复用业务 Service。
- RAG：上传 PDF/DOCX/TXT/MD → 文档解析 → 异步索引任务 → 分块、向量化及 Qdrant 写入 → 权限过滤检索 → AI 结合引用回答。支持重试、分块预览和重建索引。

## 构建与验收

```powershell
cd E:\intead\4\backend
mvn -B clean test package
mvn -B spotless:check
cd ..\frontend
npm ci
npm run format:check
npm run build
```

后端可执行产物：`backend/xuetu-app/target/xuetu-app-2.0.0.jar`。前端产物：`frontend/dist/`。

推荐在独立测试容器运行完整接口验收：

```powershell
cd E:\intead\4
.\scripts\verify.ps1
```

测试容器使用独立项目名、独立数据卷与 29888 端口，避免污染日常演示数据。

## 项目文档

- [最终功能完善实施方案](docs/最终功能完善实施方案.md)：学习规划、审批、预警、运营分析及角色工具清单。
- [MinIO 业务附件实施说明](docs/MinIO业务附件实施说明.md)：教学、工单附件存储与权限、事务补偿及运维统计。
- [多角色 AI 与课程资源实施方案](docs/多角色AI与课程资源实施方案.md)：权限矩阵、资源发布流程与验收范围。
- [项目计划书](项目计划书.md)：需求、功能、扩展计划及验收目标。
- [启动与部署说明](启动与部署说明.md)：Docker 和本地自建中间件。
- [开发规范](开发规范.md)：分层、Maven 依赖、事务、DTO、代码规范与开发流程。
- [接口文档](接口文档.md)：三种角色的主要业务 API、响应与错误约定。
- [业务数据字典](业务数据字典.md)：表归属、关系与状态流转。
- [实训分工与答辩指南](实训分工与答辩指南.md)：组员分工、演示方案和 AI Tools 清单。

- [验收报告](验收报告.md)：实际构建、业务验收结果。
- [代码审查整改记录](代码审查整改记录.md)：代码规范、安全、查询性能整改和最新回归验收。
- [页面预览](docs/页面预览.md)：三端运行界面及移动端示例。

- [界面设计说明](docs/UI设计说明.md)：主题色、页面布局及自绘线稿插画。
