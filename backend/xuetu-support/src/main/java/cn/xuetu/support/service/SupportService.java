package cn.xuetu.support.service;

import cn.xuetu.support.dto.FavoriteView;
import cn.xuetu.support.dto.TicketView;
import java.util.List;

/** Business service contract. */
public interface SupportService {
    List<FavoriteView> favorites(long student);

    List<FavoriteView> favorite(long student, long courseId);

    List<FavoriteView> unfavorite(long student, long course);

    List<TicketView> myTickets(long student);

    List<TicketView> adminTickets(String status);

    TicketView createTicket(
            long student, String title, String category, String content, Long orderId);

    TicketView reply(long student, long id, String content);

    TicketView adminReply(long admin, long id, String content, String nextStatus, String priority);
}
