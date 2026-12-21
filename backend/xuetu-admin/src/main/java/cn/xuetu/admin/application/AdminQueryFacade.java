package cn.xuetu.admin.application;

import cn.xuetu.admin.dto.AdminLearning;
import cn.xuetu.admin.dto.AdminOrder;
import cn.xuetu.admin.dto.StudentView;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;

public interface AdminQueryFacade {
    PageResult<StudentView> learners(String keyword, PageQuery page);

    PageResult<AdminOrder> orders(String keyword, String status, PageQuery page);

    PageResult<AdminLearning> learning(String keyword, String status, PageQuery page);
}
