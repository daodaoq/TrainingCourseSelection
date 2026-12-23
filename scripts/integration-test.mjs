import assert from "node:assert/strict";

const base = process.argv[2] || "http://localhost:29888";
const suffix = String(Date.now()).slice(-8);
let checks = 0;

function check(condition, description) {
  assert.ok(condition, description);
  checks++;
  console.log("PASS:", description);
}

class Client {
  cookie = "";
  async request(method, path, body, expected = 200) {
    const headers = this.cookie ? { Cookie: this.cookie } : {};
    let payload;
    if (body instanceof FormData) payload = body;
    else if (body !== undefined) {
      headers["Content-Type"] = "application/json; charset=utf-8";
      payload = JSON.stringify(body);
    }
    const response = await fetch(base + "/api" + path, {
      method,
      headers,
      body: payload,
    });
    const cookie = response.headers.get("set-cookie");
    if (cookie) this.cookie = cookie.split(";")[0];
    const data = await response.json().catch(() => null);
    const allowed = Array.isArray(expected) ? expected : [expected];
    if (!allowed.includes(response.status))
      throw new Error(
        method +
          " " +
          path +
          " expected " +
          expected +
          " got " +
          response.status +
          " " +
          JSON.stringify(data),
      );
    return data;
  }
  get(path, expected = 200) {
    return this.request("GET", path, undefined, expected);
  }
  post(path, body, expected = [200, 201, 202]) {
    return this.request("POST", path, body, expected);
  }
  put(path, body, expected = 200) {
    return this.request("PUT", path, body, expected);
  }
  delete(path, expected = 200) {
    return this.request("DELETE", path, undefined, expected);
  }
  async login(username, password) {
    return this.post("/auth/login", { username, password });
  }
}
const admin = new Client(),
  first = new Client(),
  second = new Client(),
  teacher = new Client(),
  anotherTeacher = new Client();
const user1 = "qa_a_" + suffix,
  user2 = "qa_b_" + suffix;
const password = "Practice123!",
  changed = "Practice456!";
const register = (client, username, name) =>
  client.post(
    "/auth/register",
    {
      username,
      displayName: name,
      password,
      phone: "13800138000",
      email: username + "@example.test",
    },
    201,
  );
const date = (days) => {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toLocaleDateString("sv-SE");
};
const dateAt = (days, time) => date(days) + "T" + time + ":00";
const ts = (id) => "/orders/" + id;

try {
  check(
    (await admin.login("admin", "Admin123!")).role === "ADMIN",
    "admin login",
  );
  await register(first, user1, "验收学员 A");
  await register(second, user2, "验收学员 B");
  check(
    (await first.login(user1, password)).role === "STUDENT",
    "student registration and login",
  );
  await second.login(user2, password);
  check(
    (await first.get("/admin/dashboard", 403)).message != null,
    "student denied admin API",
  );
  // Encoded path segments must retain the authorization policy of the matched route.
  await first.get("/%61dmin/dashboard", [400, 403, 404]);
  await first.get("/%74eacher/dashboard", [400, 403, 404]);
  await first.get("/%61dmin/knowledge/imports", [400, 403, 404]);
  check(true, "encoded admin/teacher paths cannot bypass role checks");
  const profile = await first.put("/account/profile", {
    displayName: "验收学员 A",
    phone: "13800138001",
    email: user1 + "@example.test",
    bio: "实训测试",
    learningGoal: "完成测验",
  });
  check(profile.learningGoal === "完成测验", "profile update");
  await first.post("/account/password", {
    currentPassword: password,
    newPassword: changed,
  });
  await first.get("/auth/me", 401);
  check(
    (await first.login(user1, changed)).username === user1,
    "password change invalidates prior session",
  );
  const accounts = await admin.get(
    "/admin/accounts/page?size=1&keyword=" + encodeURIComponent(user2),
  );
  check(
    accounts.total === 1 && accounts.items[0].username === user2,
    "admin live account SQL pagination",
  );
  const secondAccount = accounts.items[0];
  await admin.put("/admin/accounts/" + secondAccount.id + "/enabled", {
    enabled: false,
  });
  await second.get("/auth/me", 401);
  check(true, "disabled account session blocked");
  await admin.put("/admin/accounts/" + secondAccount.id + "/enabled", {
    enabled: true,
  });
  await second.login(user2, password);

  const course = await admin.post("/admin/courses", {
    title: "综合验收课程 " + suffix,
    category: "信息技术",
    level: "入门",
    summary: "端到端验收",
    description: "验证教学和交易",
    audience: "测试学员",
    syllabus: "章节一|实践",
    hours: 8,
    price: 1500,
    icon: "code",
    color: "blue",
  });
  const classInput = {
    courseId: course.id,
    name: "综合验收班 " + suffix,
    instructor: "实训教师",
    location: "在线教室",
    format: "线上",
    schedule: "每日",
    startDate: date(5),
    endDate: date(20),
    capacity: 1,
  };
  const training = await admin.post("/admin/classes", classInput);
  const teacherUsername = "qa_teacher_" + suffix;
  const instructor = await admin.post("/admin/instructors", {
    username: teacherUsername,
    password,
    displayName: "实训教师",
    specialty: "企业级开发",
    email: teacherUsername + "@example.test",
    phone: "13800138028",
    bio: "综合验收讲师",
  });
  check(
    (await teacher.login(teacherUsername, password)).role === "TEACHER",
    "created instructor uses teacher role",
  );
  check(
    (await anotherTeacher.login("teacher_zhao", "Teacher123!")).role ===
      "TEACHER",
    "demo teacher login",
  );
  await first.get("/teacher/dashboard", 403);
  await teacher.get("/admin/dashboard", 403);
  await teacher.get("/orders", 403);
  await teacher.put(
    "/account/profile",
    {
      displayName: "越权姓名",
      phone: "13800138000",
      email: teacherUsername + "@example.test",
      bio: "",
      learningGoal: "",
    },
    403,
  );
  check(true, "student and instructor role boundaries");
  await teacher.get("/teacher/classes/" + training.id, 403);
  await admin.post(
    "/admin/instructors/" + instructor.id + "/classes/" + training.id,
  );
  check(
    (await teacher.get("/teacher/dashboard")).classes.some(
      (c) => c.id === training.id,
    ),
    "teacher sees assigned class",
  );
  await anotherTeacher.get("/teacher/classes/" + training.id, 403);
  check(true, "instructor cannot access another teacher class");
  const details = await first.get("/courses/" + course.id + "/overview");
  check(details.availableSeats === 1, "course overview and real seats");
  check(
    (await first.get("/courses/page?keyword=" + encodeURIComponent(suffix)))
      .total >= 1,
    "paginated catalog",
  );
  await first.get("/courses/page?page=0&size=101", 400);
  const workspace = await first.get("/assistant/workspace");
  check(
    workspace.status.toolCount === 55 && Array.isArray(workspace.conversations),
    "assistant workspace aggregate and 55 registered tools",
  );

  const campaign = await admin.post("/admin/marketing/campaigns", {
    title: "验收优惠券 " + suffix,
    description: "固定减免",
    discountType: "FIXED",
    discountValue: 200,
    minSpend: 1000,
    courseId: course.id,
    totalStock: 5,
    startAt: dateAt(-1, "08:00"),
    endAt: dateAt(30, "22:00"),
  });
  await admin.post(
    "/admin/marketing/campaigns/" + campaign.campaign.id + "/activate",
  );
  const coupon = await first.post(
    "/marketing/campaigns/" + campaign.campaign.id + "/claim",
  );
  const quote = await first.get(
    "/orders/checkout/" + training.id + "?couponId=" + coupon.id,
  );
  check(
    quote.pricing.discountAmount === 200 &&
      quote.pricing.payableAmount === 1300,
    "coupon quote",
  );
  const order = await first.post("/orders", {
    classId: training.id,
    couponId: coupon.id,
  });
  check(
    order.amount === 1300 && order.pricing.originalAmount === 1500,
    "coupon applied to order",
  );
  check(
    (await first.get("/marketing/coupons")).find((x) => x.id === coupon.id)
      .status === "RESERVED",
    "coupon reserved",
  );
  const paid = await first.post(ts(order.id) + "/pay");
  check(paid.status === "PAID", "payment succeeds");
  check(
    (await first.get("/marketing/coupons")).find((x) => x.id === coupon.id)
      .status === "USED",
    "coupon consumed",
  );
  check(
    (await first.get("/finance/overview")).summary.totalPayment === 1300,
    "payment ledger",
  );
  const invoice = await first.post("/finance/invoices", {
    orderId: order.id,
    invoiceTitle: "综合验收学员",
    titleType: "PERSONAL",
    email: user1 + "@example.test",
  });
  const issued = await admin.post(
    "/admin/finance/invoices/" + invoice.invoice.id + "/review",
    {
      decision: "ISSUE",
      note: "验收通过",
    },
  );
  check(
    issued.invoice.status === "ISSUED" && issued.invoice.invoiceNo,
    "invoice issued",
  );
  const waiting = await second.post("/waitlist/classes/" + training.id);
  check(
    waiting.status === "WAITING" && waiting.position === 1,
    "full class FIFO waitlist",
  );
  const refundRequest = await first.post(ts(order.id) + "/refund", { reason: "综合验收模拟退费" });
  check(refundRequest.status === "PENDING" && (await first.get(ts(order.id))).status === "PAID", "refund awaits approval");
  await admin.post("/admin/order-changes/" + refundRequest.id + "/review", {decision:"APPROVE", note:"验收通过"});
  check(
    (await first.get("/finance/overview")).summary.totalRefund === 1300,
    "refund ledger",
  );
  check(
    (await first.get("/finance/invoices"))[0].invoice.status === "VOID",
    "refund voids invoice",
  );
  check(
    (await first.get("/marketing/coupons")).find((x) => x.id === coupon.id)
      .status === "AVAILABLE",
    "refund returns coupon",
  );
  const offered = (await second.get("/waitlist")).find(
    (x) => x.id === waiting.id,
  );
  check(
    offered.status === "OFFERED" && offered.expiresAt,
    "waitlist promoted with deadline",
  );
  await first.post("/orders", { classId: training.id }, 409);
  check(true, "ordinary enrollment respects waitlist priority");
  const claimed = await second.post("/waitlist/" + waiting.id + "/claim");
  check(
    claimed.status === "PENDING" &&
      (await second.get("/waitlist")).find((x) => x.id === waiting.id)
        .status === "FULFILLED",
    "waitlist claim actual order",
  );
  await second.post(ts(claimed.id) + "/cancel");
  const learningOrder = await first.post("/orders", { classId: training.id });
  await first.post(ts(learningOrder.id) + "/pay");

  await admin.put("/admin/classes/" + training.id, {
    ...classInput,
    startDate: date(-2),
    endDate: date(10),
  });
  const roster = await teacher.get("/teacher/classes/" + training.id);
  check(
    roster.students.length === 1 &&
      roster.students[0].displayName === "验收学员 A",
    "teacher class roster has paid learning student",
  );
  const lesson = await teacher.post(
    "/teacher/classes/" + training.id + "/lessons",
    {
      classId: training.id,
      title: "课时签到验收",
      objective: "学习目标",
      content: "课时内容",
      startAt: dateAt(-1, "09:00"),
      endAt: dateAt(-1, "10:00"),
      sortOrder: 1,
    },
  );
  const overlappingClass = await admin.post("/admin/classes", {
    ...classInput,
    name: "课时冲突验收 " + suffix,
    startDate: date(-2),
    endDate: date(10),
  });
  await admin.post(
    "/admin/instructors/" + instructor.id + "/classes/" + overlappingClass.id,
  );
  const overlap = {
    classId: overlappingClass.id,
    title: "冲突课时",
    objective: "测试冲突",
    content: "不应保存",
    startAt: dateAt(-1, "09:30"),
    endAt: dateAt(-1, "10:30"),
    sortOrder: 1,
  };
  await teacher.post(
    "/teacher/classes/" + overlappingClass.id + "/lessons",
    overlap,
    409,
  );
  check(true, "teacher cross-class scheduling conflict");
  await teacher.post(
    "/teacher/classes/" + training.id + "/lessons",
    overlap,
    400,
  );
  await anotherTeacher.put(
    "/teacher/classes/" + training.id + "/lessons/" + lesson.id,
    { ...overlap, classId: training.id },
    403,
  );
  check(true, "teacher mutations deny mismatched class and other instructors");
  const assignment = await teacher.post(
    "/teacher/classes/" + training.id + "/assignments",
    {
      classId: training.id,
      title: "作业验收",
      instructions: "提交实践总结",
      deadline: dateAt(3, "22:00"),
      maxScore: 100,
    },
  );
  const track = await first.post(
    "/teaching/lessons/" + lesson.id + "/check-in",
  );
  check(
    track.record.progress === 100 && track.lessons[0].completed,
    "lesson completion updates learning",
  );
  const submission = await first.post(
    "/teaching/assignments/" + assignment.id + "/submit",
    {
      content: "我已完成实训作业。",
    },
  );
  await anotherTeacher.post(
    "/teacher/submissions/" + submission.submission.id + "/grade",
    { score: 92, feedback: "越权" },
    403,
  );
  const graded = await teacher.post(
    "/teacher/submissions/" + submission.submission.id + "/grade",
    {
      score: 92,
      feedback: "完成良好",
    },
  );
  check(
    graded.status === "GRADED" && graded.score === 92,
    "assigned teacher can grade assignment, outsiders blocked",
  );
  const question = await admin.post("/admin/assessment/questions", {
    courseId: course.id,
    questionType: "SINGLE",
    prompt: "测试题：1+1 等于几？",
    options: [
      { key: "A", text: "1" },
      { key: "B", text: "2" },
    ],
    correct: ["B"],
    explanation: "1+1=2",
    difficulty: "EASY",
  });
  const paper = await admin.post("/admin/assessment/papers", {
    classId: training.id,
    title: "结业考试验收",
    instructions: "独立完成",
    durationMinutes: 20,
    passScore: 60,
    maxAttempts: 2,
    required: true,
    startAt: dateAt(-1, "09:00"),
    endAt: dateAt(2, "22:00"),
    items: [{ questionId: question.id, points: 100 }],
  });
  await admin.post("/admin/assessment/papers/" + paper.paper.id + "/publish");
  check(
    !(await first.get("/teaching/certificates/eligibility/" + track.record.id))
      .eligible,
    "required exam blocks certificate",
  );
  const attempt = await first.post(
    "/assessment/exams/" + paper.paper.id + "/start",
  );
  check(
    attempt.items.length === 1 && !("correctAnswers" in attempt.items[0]),
    "exam start does not expose answers",
  );
  await second.get("/assessment/attempts/" + attempt.attempt.id, 404);
  const result = await first.post(
    "/assessment/attempts/" + attempt.attempt.id + "/submit",
    {
      answers: [{ itemId: attempt.items[0].id, selected: ["B"] }],
    },
  );
  check(
    result.attempt.passed &&
      result.attempt.score === 100 &&
      result.results[0].correct,
    "automatic exam scoring and explanation",
  );
  const teacherResults = await teacher.get(
    "/teacher/classes/" + training.id + "/exams/" + paper.paper.id + "/results",
  );
  check(
    teacherResults.length === 1 && teacherResults[0].attempt.score === 100,
    "teacher sees exam results for assigned class",
  );
  await anotherTeacher.get(
    "/teacher/classes/" + training.id + "/exams/" + paper.paper.id + "/results",
    403,
  );
  const center = await first.get("/teaching/overview");
  check(
    center.completedLessons === 1 &&
      center.pendingAssignments === 0 &&
      center.tracks.length === 1,
    "teaching center aggregate reflects lesson and assignment",
  );
  const certificate = await first.post(
    "/teaching/certificates/" + track.record.id + "/issue",
  );
  check(
    certificate.code.startsWith("XT-CERT-"),
    "certificate issued after required exam",
  );
  check(
    (await first.post("/teaching/certificates/" + track.record.id + "/issue"))
      .id === certificate.id,
    "certificate issuance idempotent",
  );

  const evaluationPath = "/evaluations/courses/" + course.id;
  const ratingBefore = await first.get(evaluationPath);
  check(
    ratingBefore.eligibility.eligible && ratingBefore.summary.count === 0,
    "evaluation eligibility follows paid learning progress",
  );
  check(
    !(await second.get(evaluationPath)).eligibility.eligible,
    "non-enrolled learner cannot evaluate",
  );
  const reviewInput = {
    recordId: track.record.id,
    overall: 5,
    contentRating: 5,
    instructorRating: 4,
    serviceRating: 5,
    comment: "课程内容实用，讲师反馈很及时。",
    anonymous: true,
  };
  await second.put(evaluationPath, reviewInput, 404);
  await first.put(evaluationPath, { ...reviewInput, overall: 0 }, 400);
  check(true, "evaluation ownership and rating validation");
  const reviewPrompt =
    "提交评价 课程 #" +
    course.id +
    " 总体5 内容5 授课4 服务5 匿名 评论：课程内容实用，讲师反馈很及时。";
  const reviewChat = await first.post("/assistant/chat", {
    message: reviewPrompt,
    history: [],
  });
  const reviewCard = reviewChat.actions.find((a) => a.type === "REVIEW_SUBMIT");
  check(
    reviewCard && !(await first.get("/evaluations/mine")).length,
    "AI prepares evaluation without writing before confirmation",
  );
  await second.post("/assistant/confirm", { token: reviewCard.token }, 409);
  const savedReview = (
    await first.post("/assistant/confirm", {
      token: reviewCard.token,
      conversationId: reviewChat.conversationId,
    })
  ).result;
  await first.post("/assistant/confirm", { token: reviewCard.token }, 409);
  check(
    savedReview.status === "PENDING" && savedReview.anonymous,
    "evaluation confirmation is owner-bound and single use",
  );
  check(
    (await second.get(evaluationPath)).reviews.total === 0,
    "pending review hidden from other students",
  );
  const moderationPath = "/admin/evaluations/" + savedReview.id + "/moderate";
  await admin.post(moderationPath, { decision: "REJECT", note: "" }, 400);
  await admin.post(moderationPath, {
    decision: "REJECT",
    note: "请补充具体学习感受",
  });
  check(
    (await first.get("/evaluations/mine"))[0].status === "REJECTED",
    "moderation rejection and owner feedback",
  );
  const resubmitted = await first.put(evaluationPath, {
    ...reviewInput,
    comment: "课程内容实用，项目练习帮助我掌握工作流程。",
  });
  check(
    resubmitted.id === savedReview.id &&
      resubmitted.status === "PENDING" &&
      !resubmitted.moderationNote,
    "review edit reuses same record and restarts moderation",
  );
  await admin.post(moderationPath, { decision: "APPROVE", note: "审核通过" });
  const published = await second.get(evaluationPath);
  check(
    published.summary.count === 1 &&
      published.summary.overall === 5 &&
      published.summary.distribution["5"] === 1,
    "published evaluation aggregation",
  );
  check(
    published.reviews.items[0].author === "匿名学员" &&
      !("studentId" in published.reviews.items[0]),
    "anonymous public evaluation masks personal identity",
  );
  const teacherReviewPath = "/teacher/classes/" + training.id + "/evaluations";
  check(
    (await teacher.get(teacherReviewPath)).reviews.items.length === 1,
    "assigned teacher sees published evaluations",
  );
  await anotherTeacher.get(teacherReviewPath, 403);
  await anotherTeacher.post(
    teacherReviewPath + "/" + savedReview.id + "/reply",
    { content: "越权回复" },
    403,
  );
  await teacher.post(teacherReviewPath + "/" + savedReview.id + "/reply", {
    content: "谢谢反馈，后续将增加更多项目练习。",
  });
  check(
    (
      await second.get(evaluationPath)
    ).reviews.items[0].instructorReply?.includes("项目练习"),
    "teacher response shown publicly",
  );
  await admin.post(moderationPath, { decision: "HIDE", note: "复核中" });
  check(
    (await second.get(evaluationPath)).summary.count === 0,
    "hidden reviews excluded from ratings",
  );
  await admin.post(moderationPath, { decision: "RESTORE", note: "复核通过" });
  const scoreReply = await first.post("/assistant/chat", {
    message: "查看课程 #" + course.id + " 的评价",
    history: [],
  });
  check(
    scoreReply.answer.includes("综合评分") &&
      scoreReply.tools.includes("课程评分统计"),
    "AI queries actual published reviews",
  );

  await admin.delete("/admin/instructors/classes/" + overlappingClass.id);
  await teacher.get("/teacher/classes/" + overlappingClass.id, 403);
  await admin.delete("/admin/classes/" + overlappingClass.id);
  check(
    true,
    "unassignment revokes teacher access and unused class can be deleted",
  );
  await admin.post("/admin/instructors/" + instructor.id + "/disable");
  await teacher.get("/auth/me", 401);
  await admin.post("/admin/instructors/" + instructor.id + "/enable");
  await teacher.login(teacherUsername, password);
  check(
    (await teacher.get("/teacher/dashboard")).classCount === 1,
    "teacher enable/disable invalidates sessions",
  );

  const ticket = await first.post("/support/tickets", {
    title: "课程验收咨询",
    category: "教学服务",
    content: "请确认作业成绩",
    orderId: learningOrder.id,
  });
  const replied = await admin.post(
    "/admin/support/tickets/" + ticket.id + "/reply",
    {
      content: "已确认成绩。",
      status: "RESOLVED",
      priority: "HIGH",
    },
  );
  check(
    replied.status === "RESOLVED" && replied.messages.length === 2,
    "ticket response workflow",
  );
  const support = await first.get("/support/overview");
  check(
    support.tickets.some((t) => t.id === ticket.id) &&
      support.orders.some((o) => o.id === learningOrder.id),
    "support overview aggregates correct owned resources",
  );
  let notices = [];
  for (let i = 0; i < 60; i++) {
    notices = await first.get("/support/notifications");
    if (
      notices.some((n) => n.title === "咨询工单已解决") &&
      notices.some((n) => n.type === "TEACHING") &&
      notices.some((n) => n.type === "FINANCE")
    )
      break;
    await new Promise((resolve) => setTimeout(resolve, 300));
  }
  check(
    notices.some((n) => n.type === "TEACHING") &&
      notices.some((n) => n.title === "咨询工单已解决") &&
      notices.some((n) => n.type === "FINANCE"),
    "cross-domain notifications",
  );
  await first.post("/support/notifications/read-all");
  check(
    (await first.get("/support/notifications/unread")).count === 0,
    "notification mark-read",
  );

  const questionReply = await first.post("/assistant/chat", {
    message: "查看我的报名记录",
    history: [],
  });
  check(!!questionReply.conversationId, "AI persists conversation");
  await first.post("/assistant/chat", {
    message: "查看我的教学计划和作业",
    conversationId: questionReply.conversationId,
  });
  const conversation = await first.get(
    "/assistant/conversations/" + questionReply.conversationId,
  );
  check(
    conversation.messages.length === 4,
    "conversation context and history persisted",
  );
  await second.get(
    "/assistant/conversations/" + questionReply.conversationId,
    404,
  );
  for (const [prompt, label] of [
    ["查看我的优惠券", "优惠券"],
    ["查看我的考试", "考试"],
    ["查看我的交易流水", "流水"],
  ]) {
    const reply = await first.post("/assistant/chat", {
      message: prompt,
      history: [],
    });
    check(
      reply.answer.includes(label) && reply.tools.length > 0,
      "AI operational tool: " + label,
    );
  }
  const textBody =
    "实训知识检索 唯一知识口令 竹影星河 智能餐厅数据流水 " +
    suffix +
    "。该课程专门学习竹影星河数据建模与流程优化。";
  const form = new FormData();
  form.append("title", "隔离知识文档 " + suffix);
  form.append(
    "file",
    new Blob([textBody], { type: "text/markdown" }),
    "knowledge-" + suffix + ".md",
  );
  const malformed = new FormData();
  malformed.append("title", "missing-file");
  const invalidImport = await first.post("/knowledge/imports", malformed, 400);
  check(
    invalidImport.code && invalidImport.requestId,
    "missing upload field returns structured validation error",
  );
  const imported = await first.post("/knowledge/imports", form, 202);
  check(
    !!imported.id && imported.textLength > 0,
    "RAG file parser and async job submitted",
  );
  let job;
  for (let i = 0; i < 50; i++) {
    job = (await first.get("/knowledge/imports")).find(
      (j) => j.id === imported.id,
    );
    if (job?.status === "SUCCEEDED" || job?.status === "FAILED") break;
    await new Promise((resolve) => setTimeout(resolve, 1000));
  }
  check(
    job?.status === "SUCCEEDED" && job.documentId,
    "RAG worker indexes uploaded document",
  );
  const hits = await first.post("/knowledge/search", {
    query: "竹影星河 数据建模 流程优化 " + suffix,
    limit: 8,
  });
  check(
    hits.hits.some((h) => h.documentId === job.documentId),
    "RAG query finds indexed document",
  );
  check(
    (
      await first.get("/knowledge/documents/" + job.documentId + "/chunks")
    ).some((c) => c.text.includes("竹影星河")),
    "RAG chunks are inspectable",
  );
  await second.get("/knowledge/documents/" + job.documentId + "/chunks", 404);
  await second.post("/knowledge/imports/" + job.id + "/retry", undefined, 404);
  check(
    !(
      await second.post("/knowledge/search", {
        query: "竹影星河 数据建模 流程优化 " + suffix,
        limit: 8,
      })
    ).hits.some((h) => h.documentId === job.documentId),
    "RAG owner isolation across search and jobs",
  );
  check(
    (await first.post("/knowledge/documents/" + job.documentId + "/reindex"))
      .chunks > 0,
    "RAG document reindex",
  );
  check(
    (await admin.get("/admin/ai/metrics")).toolCalls > 0,
    "AI usage metrics",
  );
  check((await admin.get("/admin/audit")).total > 0, "admin operation audit");
  const studentPage = await admin.get(
    "/admin/students/page?size=1&keyword=" + encodeURIComponent(user1),
  );
  check(
    studentPage.total === 1 && studentPage.items[0].username === user1,
    "admin student SQL pagination and literal keyword",
  );
  const orderPage = await admin.get(
    "/admin/orders/page?size=1&keyword=" +
      encodeURIComponent(learningOrder.orderNo),
  );
  check(
    orderPage.total === 1 && orderPage.items[0].order.id === learningOrder.id,
    "admin order SQL pagination with assembled details",
  );
  const learningPage = await admin.get(
    "/admin/learning/page?size=1&keyword=" + encodeURIComponent(user1),
  );
  check(
    learningPage.total > 0 && learningPage.items[0].username === user1,
    "admin learning SQL pagination with assembled details",
  );
  const summary = await admin.get("/admin/finance/summary");
  check(
    summary.totalPayment >= 2800 &&
      summary.netRevenue === summary.totalPayment - summary.totalRefund,
    "admin finance SQL totals",
  );
  const ledger = await admin.get(
    "/admin/finance/transactions?size=100&keyword=" +
      encodeURIComponent(learningOrder.orderNo),
  );
  check(
    ledger.items.length > 0 &&
      ledger.items.every((row) => row.studentName && row.courseTitle),
    "finance transaction list includes batch-loaded labels",
  );
  const daily = await admin.get(
    "/admin/finance/daily?from=" + date(-1) + "&to=" + date(1),
  );
  check(
    daily.length === 3 &&
      daily.every((row) => row.netRevenue === row.payment - row.refund),
    "finance daily aggregation includes days without transactions",
  );
  const csv = await fetch(base + "/api/admin/finance/transactions/export", {
    headers: { Cookie: admin.cookie },
  });
  check(
    csv.ok && (await csv.text()).includes(learningOrder.orderNo),
    "finance CSV export contains order numbers",
  );
  const limited = new Client();
  const limitedUser = "qa_limit_" + suffix;
  await register(limited, limitedUser, "限流验证");
  const attempts = await Promise.all(
    Array.from({ length: 11 }, () =>
      limited.post(
        "/auth/login",
        { username: limitedUser, password: "IncorrectPassword!" },
        [401, 429],
      ),
    ),
  );
  check(
    attempts.filter((result) => result?.message?.includes("频繁")).length === 1,
    "Redis login limit atomically rejects the eleventh concurrent attempt",
  );
  const home = await fetch(base);
  check(
    home.headers.get("x-content-type-options") === "nosniff" &&
      home.headers.get("x-frame-options") === "DENY" &&
      !!home.headers.get("content-security-policy"),
    "nginx security headers",
  );
  console.log("ALL " + checks + " EXTENDED CHECKS PASSED");
} catch (error) {
  console.error(error);
  process.exitCode = 1;
}
