package cn.xuetu.waitlist.service;

import cn.xuetu.enrollment.dto.OrderView;
import cn.xuetu.waitlist.dto.WaitlistView;
import java.util.List;

/** Business service contract. */
public interface WaitlistService {
    List<WaitlistView> list(long student);

    List<WaitlistView> all(String status);

    WaitlistView join(long student, long classId);

    WaitlistView cancel(long student, long id);

    OrderView claim(long student, long id);
}
