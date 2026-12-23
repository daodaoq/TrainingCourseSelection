package cn.xuetu.planning.service;

import cn.xuetu.planning.dto.PlanInput;
import cn.xuetu.planning.dto.PlanView;

public interface StudyPlanService {
    PlanView preview(long account, PlanInput input);

    PlanView generate(long account, PlanInput input);

    PlanView latest(long account);

    PlanView complete(long account, long itemId, boolean completed);
}
