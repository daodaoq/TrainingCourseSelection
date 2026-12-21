package cn.xuetu.support.application;

import cn.xuetu.support.dto.SupportOverview;

public interface SupportFacade {
    SupportOverview overview(long studentId);
}
