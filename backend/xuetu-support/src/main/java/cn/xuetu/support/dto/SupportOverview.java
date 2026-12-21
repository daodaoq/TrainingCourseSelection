package cn.xuetu.support.dto;

import cn.xuetu.enrollment.dto.OrderView;
import cn.xuetu.support.entity.Notification;
import java.util.List;

public record SupportOverview(
        List<FavoriteView> favorites,
        List<TicketView> tickets,
        List<Notification> notifications,
        List<OrderView> orders,
        long openTickets,
        long unreadNotifications) {}
