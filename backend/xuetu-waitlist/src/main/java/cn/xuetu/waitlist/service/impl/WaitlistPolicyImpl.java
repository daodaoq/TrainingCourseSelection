package cn.xuetu.waitlist.service.impl;

import cn.xuetu.catalog.entity.TrainingClass;
import cn.xuetu.catalog.mapper.TrainingClassMapper;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.waitlist.entity.WaitlistEntry;
import cn.xuetu.waitlist.mapper.WaitlistMapper;
import cn.xuetu.waitlist.service.WaitlistPolicy;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WaitlistPolicyImpl implements WaitlistPolicy {
    private final WaitlistMapper entries;
    private final TrainingClassMapper classes;
    private final NotificationPublisher notifications;

    public WaitlistPolicyImpl(
            WaitlistMapper entries,
            TrainingClassMapper classes,
            NotificationPublisher notifications) {
        this.entries = entries;
        this.classes = classes;
        this.notifications = notifications;
    }

    @Override
    public List<WaitlistEntry> active(long classId) {
        return entries.selectList(
                new QueryWrapper<WaitlistEntry>()
                        .eq("class_id", classId)
                        .in("status", "WAITING", "OFFERED")
                        .orderByAsc("created_at", "id"));
    }

    @Override
    public List<WaitlistEntry> activeLocked(long classId) {
        return entries.selectList(
                new QueryWrapper<WaitlistEntry>()
                        .eq("class_id", classId)
                        .in("status", "WAITING", "OFFERED")
                        .orderByAsc("created_at", "id")
                        .last("FOR UPDATE"));
    }

    private List<WaitlistEntry> eligible(long classId) {
        LocalDateTime now = LocalDateTime.now();
        return active(classId).stream()
                .filter(
                        e ->
                                !e.status.equals("OFFERED")
                                        || e.expiresAt == null
                                        || e.expiresAt.isAfter(now))
                .toList();
    }

    @Override
    public String reservationRestriction(long student, long classId, int remaining) {
        if (remaining <= 0) {
            return "该班级学位已满";
        }
        var queue = eligible(classId);
        if (queue.size() < remaining) {
            return null;
        }
        return queue.stream().limit(remaining).anyMatch(e -> e.studentId == student)
                ? null
                : "当前剩余学位优先提供给候补学员";
    }

    @Override
    public void checkReservation(long student, long classId, int remaining) {
        refresh(classId, remaining);
        var queue = activeLocked(classId);
        if (remaining <= 0) {
            throw ApiException.conflict("该班级学位已满");
        }
        if (queue.size() >= remaining
                && queue.stream().limit(remaining).noneMatch(e -> e.studentId == student)) {
            throw ApiException.conflict("当前剩余学位优先提供给候补学员");
        }
    }

    @Override
    public void reservationCompleted(long student, long classId, long orderId, int remaining) {
        activeLocked(classId).stream()
                .filter(e -> e.studentId == student)
                .findFirst()
                .ifPresent(
                        e -> {
                            e.status = "FULFILLED";
                            e.orderId = orderId;
                            e.updatedAt = LocalDateTime.now();
                            entries.updateById(e);
                        });
        refresh(classId, remaining);
    }

    @Override
    public void seatsChanged(long classId, int remaining) {
        refresh(classId, remaining);
    }

    @Override
    public void refresh(long classId, int remaining) {
        LocalDateTime now = LocalDateTime.now();
        TrainingClass c = classes.selectById(classId);
        if (c == null) {
            return;
        }
        List<WaitlistEntry> active = activeLocked(classId);
        if (!c.startDate.isAfter(LocalDate.now())) {
            for (var e : active) {
                e.status = "EXPIRED";
                e.updatedAt = now;
                entries.updateById(e);
                notifications.publish(
                        e.studentId, "WAITLIST", "候补已结束", c.name + " 已开课，候补自动结束。", "/waitlist");
            }
            return;
        }
        for (var e : active) {
            if ("OFFERED".equals(e.status) && e.expiresAt != null && !e.expiresAt.isAfter(now)) {
                e.status = "EXPIRED";
                e.updatedAt = now;
                entries.updateById(e);
                notifications.publish(
                        e.studentId, "WAITLIST", "候补领取已过期", c.name + " 的优先领取时间已结束。", "/waitlist");
            }
        }
        var current = active.stream().filter(e -> !"EXPIRED".equals(e.status)).toList();
        for (int i = 0; i < current.size(); i++) {
            WaitlistEntry e = current.get(i);
            if (i < remaining && e.status.equals("WAITING")) {
                e.status = "OFFERED";
                e.offeredAt = now;
                e.expiresAt = now.plusHours(24);
                e.updatedAt = now;
                entries.updateById(e);
                notifications.publish(
                        e.studentId,
                        "WAITLIST",
                        "你有可领取的候补学位",
                        c.name + " 已开放一个学位，请在 24 小时内领取。",
                        "/waitlist");
            } else if (i >= remaining && e.status.equals("OFFERED")) {
                entries.update(
                        null,
                        new UpdateWrapper<WaitlistEntry>()
                                .eq("id", e.id)
                                .set("status", "WAITING")
                                .set("offered_at", null)
                                .set("expires_at", null)
                                .set("updated_at", now));
            }
        }
    }

    @Transactional
    @Override
    public void maintain(long classId) {
        var c = classes.lock(classId);
        if (c != null) {
            refresh(classId, c.capacity - c.taken);
        }
    }

    @Override
    public List<Long> activeClassIds() {
        return entries
                .selectList(
                        new QueryWrapper<WaitlistEntry>()
                                .in("status", "WAITING", "OFFERED")
                                .select("class_id")
                                .groupBy("class_id"))
                .stream()
                .map(e -> e.classId)
                .toList();
    }
}
