package cn.xuetu.teaching.application;

import cn.xuetu.teaching.dto.TeachingCenterView;

public interface TeachingCenterFacade {
    TeachingCenterView overview(long studentId);
}
