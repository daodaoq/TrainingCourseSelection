package cn.xuetu.assistant.tool;

import cn.xuetu.assistant.service.ActionRegistry;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.support.service.NotificationService;
import cn.xuetu.support.service.SupportService;
import cn.xuetu.teaching.service.TeachingService;
import cn.xuetu.waitlist.service.WaitlistService;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.ai.tool.annotation.Tool;

public class ExtendedTools {
    private final long student;
    private final BusinessTools parent;
    private final ActionRegistry registry;
    private final CatalogService catalog;
    private final WaitlistService waitlist;
    private final TeachingService teaching;
    private final SupportService support;
    private final NotificationService notices;

    public ExtendedTools(
            long student,
            BusinessTools parent,
            ActionRegistry registry,
            CatalogService catalog,
            WaitlistService waitlist,
            TeachingService teaching,
            SupportService support,
            NotificationService notices) {
        this.student = student;
        this.parent = parent;
        this.registry = registry;
        this.catalog = catalog;
        this.waitlist = waitlist;
        this.teaching = teaching;
        this.support = support;
        this.notices = notices;
    }

    @Tool(description = "查询本人候补记录、排队顺位、可领取学位和截止时间")
    public Object listWaitlist() {
        return parent.run("候补记录", () -> waitlist.list(student));
    }

    @Tool(description = "查询本人收藏的职业培训课程")
    public Object myFavorites() {
        return parent.run("课程收藏", () -> support.favorites(student));
    }

    @Tool(description = "查询本人已缴费班级的课时、签到、作业、分数和证书资格")
    public Object myTeachingPlan() {
        return parent.run("教学计划", () -> teaching.tracks(student));
    }

    @Tool(description = "查询本人咨询工单、处理状态、教务回复")
    public Object myTickets() {
        return parent.run("咨询工单", () -> support.myTickets(student));
    }

    @Tool(description = "查询本人站内通知。onlyUnread 为 true 时只返回未读")
    public Object myNotifications(boolean onlyUnread) {
        return parent.run("站内通知", () -> notices.list(student, onlyUnread));
    }

    @Tool(description = "检查指定学习档案是否满足结业及领取证书条件")
    public Object certificateEligibility(long recordId) {
        return parent.run("证书资格", () -> teaching.certificateEligibility(student, recordId));
    }

    @Tool(description = "学员明确要求加入指定班级候补队列时生成确认卡，班级ID需为真实值")
    public Object prepareJoinWaitlist(long classId) {
        return parent.prepare("生成候补操作", "WAITLIST_JOIN", classId, 0);
    }

    @Tool(description = "生成取消本人候补记录的待确认卡，entryId 为候补记录数字ID")
    public Object prepareCancelWaitlist(long entryId) {
        return parent.prepare("生成取消候补", "WAITLIST_CANCEL", entryId, 0);
    }

    @Tool(description = "根据可领取的候补记录数字ID生成领取学位卡")
    public Object prepareClaimWaitlist(long entryId) {
        return parent.prepare("生成领取候补", "WAITLIST_CLAIM", entryId, 0);
    }

    @Tool(description = "生成收藏指定课程的确认卡")
    public Object prepareFavorite(long courseId) {
        return parent.prepare("生成收藏操作", "FAVORITE", courseId, 0);
    }

    @Tool(description = "生成移除指定课程收藏的确认卡")
    public Object prepareUnfavorite(long courseId) {
        return parent.prepare("生成移除收藏", "UNFAVORITE", courseId, 0);
    }

    @Tool(description = "学员明确要求确认已完成指定课时的学习签到时生成操作卡，参数为课时数字ID")
    public Object prepareCheckIn(long lessonId) {
        return parent.prepare("生成课时签到", "CHECK_IN", lessonId, 0);
    }

    @Tool(description = "学员明确要求提交自己提供的作业正文时生成操作卡，不擅自为学员生成答案")
    public Object prepareAssignmentSubmission(long assignmentId, String content) {
        return parent.textCard(
                "生成作业提交", () -> registry.prepareAssignment(student, assignmentId, content));
    }

    @Tool(description = "学员明确要求申领指定学习档案的结业证书时生成确认卡")
    public Object prepareCertificate(long recordId) {
        return parent.prepare("生成证书申领", "CERTIFICATE", recordId, 0);
    }

    @Tool(description = "为学员明确要求提交的咨询生成工单确认卡。category 必须为 课程咨询、报名订单、教学服务、账户问题 或 其他")
    public Object prepareSupportTicket(String title, String category, String content) {
        return parent.textCard(
                "生成咨询工单", () -> registry.prepareTicket(student, title, category, content));
    }

    @Tool(description = "学员明确要求将全部站内通知标记已读时生成确认卡")
    public Object prepareReadAllNotifications() {
        return parent.prepare("生成通知已读", "READ_NOTICES", 0, 0);
    }

    /** Model-free demo router: it reuses the exact same tool services and confirmation cards. */
    public String local(String question) {
        String q = question.toLowerCase(Locale.ROOT);
        boolean policy = has(q, "规则", "怎么", "条件", "如何", "政策", "流程");
        if (has(q, "候补", "排队")) {
            if (policy) {
                return "满班时可加入候补队列，按加入顺序获得 24 小时优先领取资格。领取后生成待缴费订单，逾期自动转给下一位。";
            }
            var id = number(q, "候补(?:记录)?\\s*[#：:]?\\s*(\\d+)");
            if (has(q, "取消", "退出") && id != null) {
                return prepared(prepareCancelWaitlist(id));
            }
            if (has(q, "领取", "领学位", "确认领取") && id != null) {
                return prepared(prepareClaimWaitlist(id));
            }
            if (has(q, "加入", "帮我", "排队", "候补报名")) {
                Long classId = number(q, "(?:班级|班号)\\s*[#：:]?\\s*(\\d+)");
                if (classId != null) {
                    return prepared(prepareJoinWaitlist(classId));
                }
                var full = catalog.plans(null, null, "FULL", null);
                return "请指定需要候补的班级编号。当前满班计划：\n"
                        + String.join(
                                "\n",
                                full.stream()
                                        .map(x -> "- 班级 #" + x.id() + " " + x.name())
                                        .toList());
            }
            listWaitlist();
            var w = waitlist.list(student);
            return w.isEmpty()
                    ? "你暂无候补记录。"
                    : "你的候补记录：\n"
                            + String.join(
                                    "\n",
                                    w.stream()
                                            .map(
                                                    x ->
                                                            "- 候补 #"
                                                                    + x.id()
                                                                    + " "
                                                                    + x.className()
                                                                    + " · "
                                                                    + x.status()
                                                                    + " · 顺位 "
                                                                    + x.position())
                                            .toList());
        }
        if (q.contains("收藏")) {
            if (has(q, "查看", "我的收藏", "收藏列表") && !has(q, "帮我收藏", "取消收藏", "移除收藏")) {
                myFavorites();
                var list = support.favorites(student);
                return list.isEmpty()
                        ? "你还没有收藏课程。"
                        : "已收藏课程：\n"
                                + String.join(
                                        "\n",
                                        list.stream()
                                                .map(
                                                        f ->
                                                                "- 课程 #"
                                                                        + f.course().id
                                                                        + " "
                                                                        + f.course().title)
                                                .toList());
            }
            Long id = number(q, "课程\\s*[#：:]?\\s*(\\d+)");
            if (id == null) {
                String[] keys = {"java", "python", "ai", "新媒体", "ui", "财务", "云计算", "英语"};
                for (int i = 0; i < keys.length; i++) {
                    if (q.contains(keys[i])) {
                        id = (long) i + 1;
                        break;
                    }
                }
            }
            if (id == null) {
                return "请提供要收藏的课程名称或课程编号。";
            }
            return prepared(has(q, "取消", "移除", "删除") ? prepareUnfavorite(id) : prepareFavorite(id));
        }
        if (has(q, "课时", "签到", "作业", "教学计划", "证书")) {
            if (policy) {
                return "完成全部课时签到并达到 100% 学习进度、全部已布置作业批改及格后，可在教学中心申领结业证书。";
            }
            if (q.contains("签到") && has(q, "帮我", "确认", "办理", "我要", "完成")) {
                Long id = number(q, "课时\\s*[#：:]?\\s*(\\d+)");
                if (id != null) {
                    return prepared(prepareCheckIn(id));
                }
            }
            if (q.contains("作业") && has(q, "提交", "交作业")) {
                Long id = number(q, "作业\\s*[#：:]?\\s*(\\d+)");
                int at = question.indexOf("内容：");
                if (at < 0) {
                    at = question.indexOf("内容:");
                }
                if (id != null && at >= 0) {
                    return prepared(
                            prepareAssignmentSubmission(id, question.substring(at + 3).strip()));
                }
                return "请提供作业编号和你已经写好的正文，例如：提交作业 #1 内容：我的实践总结。";
            }
            if (q.contains("证书") && has(q, "申领", "领取", "申请", "帮我")) {
                Long id = number(q, "档案\\s*[#：:]?\\s*(\\d+)");
                if (id != null) {
                    return prepared(prepareCertificate(id));
                }
                var eligible =
                        teaching.tracks(student).stream()
                                .filter(t -> t.certificate().eligible())
                                .toList();
                if (eligible.size() == 1) {
                    return prepared(prepareCertificate(eligible.get(0).record().id()));
                }
            }
            myTeachingPlan();
            StringBuilder content = new StringBuilder("你的教学任务：\n");
            for (var t : teaching.tracks(student)) {
                content.append(
                        "**" + t.record().courseTitle() + "**（档案 #" + t.record().id() + "）\n");
                for (var l : t.lessons()) {
                    content.append(
                            "- 课时 #"
                                    + l.lesson().id
                                    + " "
                                    + l.lesson().title
                                    + " · "
                                    + (l.completed() ? "已签到" : l.canCheckIn() ? "可签到" : "未开始")
                                    + "\n");
                }
                for (var a : t.assignments()) {
                    content.append(
                            "- 作业 #"
                                    + a.assignment().id
                                    + " "
                                    + a.assignment().title
                                    + " · "
                                    + (a.submission() == null ? "未提交" : a.submission().status)
                                    + "\n");
                }
                content.append("- 证书：").append(t.certificate().reason()).append("\n");
            }
            return content.toString();
        }
        if (q.contains("工单")) {
            if (has(q, "创建", "提交", "新建") && !policy) {
                int titleAt = question.indexOf("标题："), bodyAt = question.indexOf("内容：");
                if (titleAt >= 0 && bodyAt > titleAt) {
                    return prepared(
                            prepareSupportTicket(
                                    question.substring(titleAt + 3, bodyAt).strip(),
                                    "其他",
                                    question.substring(bodyAt + 3).strip()));
                }
                return "请告诉我工单标题和详细内容，例如：创建工单 标题：线上教室问题 内容：无法进入直播课堂。";
            }
            myTickets();
            var tickets = support.myTickets(student);
            return tickets.isEmpty()
                    ? "你暂无咨询工单。"
                    : "你的咨询工单：\n"
                            + String.join(
                                    "\n",
                                    tickets.stream()
                                            .map(
                                                    t ->
                                                            "- 工单 #"
                                                                    + t.id()
                                                                    + " "
                                                                    + t.title()
                                                                    + " · "
                                                                    + t.status())
                                            .toList());
        }
        if (q.contains("通知")) {
            if (has(q, "全部已读", "标记已读", "全部标记")) {
                return prepared(prepareReadAllNotifications());
            }
            myNotifications(q.contains("未读"));
            var list = notices.list(student, q.contains("未读"));
            return list.isEmpty()
                    ? "暂无相关通知。"
                    : "你的站内通知：\n"
                            + String.join(
                                    "\n",
                                    list.stream()
                                            .limit(10)
                                            .map(n -> "- " + n.title + " · " + n.content)
                                            .toList());
        }
        return null;
    }

    private String prepared(Object result) {
        if (result instanceof Map<?, ?> m && m.containsKey("error")) {
            return String.valueOf(m.get("error"));
        }
        return "已为你准备好操作，请核对下方信息并点击确认。";
    }

    private boolean has(String text, String... parts) {
        return Arrays.stream(parts).anyMatch(text::contains);
    }

    private Long number(String text, String pattern) {
        var m = Pattern.compile(pattern).matcher(text);
        try {
            return m.find() ? Long.parseLong(m.group(1)) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
