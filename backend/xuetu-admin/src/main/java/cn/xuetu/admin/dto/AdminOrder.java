package cn.xuetu.admin.dto;

import cn.xuetu.enrollment.dto.OrderView;

public record AdminOrder(String studentName, String username, OrderView order) {}
