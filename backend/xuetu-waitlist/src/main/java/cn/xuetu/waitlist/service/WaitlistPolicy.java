package cn.xuetu.waitlist.service;

import cn.xuetu.common.contract.SeatQueuePolicy;
import cn.xuetu.waitlist.entity.WaitlistEntry;
import java.util.List;

/** Business service contract. */
public interface WaitlistPolicy extends SeatQueuePolicy {
    List<WaitlistEntry> active(long classId);

    List<WaitlistEntry> activeLocked(long classId);

    String reservationRestriction(long student, long classId, int remaining);

    void checkReservation(long student, long classId, int remaining);

    void reservationCompleted(long student, long classId, long orderId, int remaining);

    void seatsChanged(long classId, int remaining);

    void refresh(long classId, int remaining);

    void maintain(long classId);

    List<Long> activeClassIds();
}
