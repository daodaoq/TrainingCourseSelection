package cn.xuetu.auth.service;

import cn.xuetu.auth.dto.AccountAdminView;
import cn.xuetu.auth.dto.AccountProfile;
import cn.xuetu.auth.dto.PasswordChangeRequest;
import cn.xuetu.auth.dto.ProfileUpdateRequest;
import cn.xuetu.auth.dto.RegisterRequest;
import cn.xuetu.auth.dto.StudentProfile;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;

public interface StudentAccountService {
    StudentProfile register(RegisterRequest request);

    AccountProfile profile(long studentId);

    AccountProfile update(long studentId, ProfileUpdateRequest request);

    void changePassword(long studentId, PasswordChangeRequest request);

    PageResult<AccountAdminView> accounts(String keyword, PageQuery page);

    AccountAdminView setEnabled(long studentId, boolean enabled);
}
