package cn.xuetu.common.contract;

/** All mutating calls are made while holding the training_class row lock. */
public interface SeatQueuePolicy {
    String reservationRestriction(long studentId, long classId, int remaining);

    void checkReservation(long studentId, long classId, int remaining);

    void reservationCompleted(long studentId, long classId, long orderId, int remaining);

    void seatsChanged(long classId, int remaining);
}
