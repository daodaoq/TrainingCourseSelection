package cn.xuetu.auth.service;

import cn.xuetu.auth.dto.AccountAdminView;
import cn.xuetu.auth.dto.AccountProfile;
import cn.xuetu.auth.dto.PasswordChangeRequest;
import cn.xuetu.auth.dto.ProfileUpdateRequest;
import cn.xuetu.auth.dto.RegisterRequest;
import cn.xuetu.auth.dto.StudentProfile;
import java.util.List;

public interface StudentAccountService {
    StudentProfile register(RegisterRequest request);

    AccountProfile profile(long studentId);

    AccountProfile update(long studentId, ProfileUpdateRequest request);

    void changePassword(long studentId, PasswordChangeRequest request);

    List<AccountAdminView> accounts();

    AccountAdminView setEnabled(long studentId, boolean enabled);
}
