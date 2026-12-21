package cn.xuetu.support.service.impl;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.support.entity.Notification;
import cn.xuetu.support.mapper.NotificationMapper;
import cn.xuetu.support.service.NotificationService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationServiceImpl implements NotificationService {
    private final NotificationMapper mapper;

    public NotificationServiceImpl(NotificationMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void publish(long student, String type, String title, String content, String link) {
        Notification n = new Notification();
        n.studentId = student;
        n.type = type;
        n.title = title;
        n.content = content;
        n.link = link;
        n.createdAt = LocalDateTime.now();
        mapper.insert(n);
    }

    @Override
    public List<Notification> list(long student, boolean unread) {
        var q = new QueryWrapper<Notification>().eq("student_id", student);
        if (unread) {
            q.isNull("read_at");
        }
        return mapper.selectList(q.orderByDesc("created_at", "id").last("LIMIT 100"));
    }

    @Override
    public long unread(long student) {
        return mapper.selectCount(
                new QueryWrapper<Notification>().eq("student_id", student).isNull("read_at"));
    }

    @Transactional
    @Override
    public void read(long student, long id) {
        var n = mapper.selectById(id);
        if (n == null || n.studentId != student) {
            throw ApiException.missing("通知不存在");
        }
        if (n.readAt == null) {
            n.readAt = LocalDateTime.now();
            mapper.updateById(n);
        }
    }

    @Transactional
    @Override
    public void readAll(long student) {
        mapper.update(
                null,
                new UpdateWrapper<Notification>()
                        .eq("student_id", student)
                        .isNull("read_at")
                        .set("read_at", LocalDateTime.now()));
    }
}
