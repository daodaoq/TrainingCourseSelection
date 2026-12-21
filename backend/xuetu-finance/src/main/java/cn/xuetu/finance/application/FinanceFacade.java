package cn.xuetu.finance.application;

import cn.xuetu.finance.dto.StudentFinanceOverview;

public interface FinanceFacade {
    StudentFinanceOverview overview(long studentId);
}
