package cn.xuetu.search.dto;

import cn.xuetu.common.dto.PageResult;

public record OrderActivityPage(String engine, PageResult<OrderActivity> page) {}
