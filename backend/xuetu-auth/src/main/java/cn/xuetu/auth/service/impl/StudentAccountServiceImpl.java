package cn.xuetu.auth.service.impl;

import cn.xuetu.auth.dto.AccountAdminView;
import cn.xuetu.auth.dto.AccountProfile;
import cn.xuetu.auth.dto.PasswordChangeRequest;
import cn.xuetu.auth.dto.ProfileUpdateRequest;
import cn.xuetu.auth.dto.RegisterRequest;
import cn.xuetu.auth.dto.StudentProfile;
import cn.xuetu.auth.entity.AccountSetting;
import cn.xuetu.auth.entity.Student;
import cn.xuetu.auth.mapper.AccountSettingMapper;
import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.auth.security.PasswordCodec;
import cn.xuetu.auth.service.StudentAccountService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentAccountServiceImpl implements StudentAccountService {
    private final StudentMapper students;
    private final AccountSettingMapper settings;

    public StudentAccountServiceImpl(StudentMapper students, AccountSettingMapper settings) {
        this.students = students;
        this.settings = settings;
    }

    @Override
    @Transactional
    public StudentProfile register(RegisterRequest request) {
        String username = request.username().toLowerCase(java.util.Locale.ROOT);
        if (students.selectCount(new QueryWrapper<Student>().eq("username", username)) > 0) {
            throw ApiException.conflict("该账号已存在");
        }
        Student student = new Student();
        student.username = username;
        student.displayName = request.displayName().strip();
        student.phone = request.phone();
        student.email = request.email();
        student.passwordSalt = PasswordCodec.newSalt();
        student.passwordHash = PasswordCodec.encode(request.password(), student.passwordSalt);
        try {
            students.insert(student);
        } catch (DuplicateKeyException exception) {
            throw ApiException.conflict("该账号已存在");
        }
        settings.insert(newSetting(student.id));
        return toProfile(student);
    }

    @Override
    public AccountProfile profile(long studentId) {
        Student student = requireStudent(studentId);
        AccountSetting setting = settings.selectById(studentId);
        return new AccountProfile(
                toProfile(student),
                setting == null ? "" : setting.bio,
                setting == null ? "" : setting.learningGoal,
                setting == null ? null : setting.lastLoginAt,
                setting == null ? null : setting.createdAt);
    }

    @Override
    @Transactional
    public AccountProfile update(long studentId, ProfileUpdateRequest request) {
        students.lock(studentId);
        Student student = requireStudent(studentId);
        if ("TEACHER".equals(students.role(studentId))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "讲师资料由教务管理员维护");
        }
        student.displayName = request.displayName().strip();
        student.phone = request.phone();
        student.email = request.email();
        students.updateById(student);
        AccountSetting setting = mutableSetting(studentId);
        setting.bio = request.bio() == null ? "" : request.bio();
        setting.learningGoal = request.learningGoal() == null ? "" : request.learningGoal();
        setting.updatedAt = LocalDateTime.now();
        settings.updateById(setting);
        return profile(studentId);
    }

    @Override
    @Transactional
    public void changePassword(long studentId, PasswordChangeRequest request) {
        students.lock(studentId);
        Student student = requireStudent(studentId);
        if (!PasswordCodec.matches(
                request.currentPassword(), student.passwordSalt, student.passwordHash)) {
            throw ApiException.bad("原密码不正确");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw ApiException.bad("新密码须与原密码不同");
        }
        student.passwordSalt = PasswordCodec.newSalt();
        student.passwordHash = PasswordCodec.encode(request.newPassword(), student.passwordSalt);
        students.updateById(student);
        AccountSetting setting = mutableSetting(studentId);
        setting.sessionVersion++;
        setting.updatedAt = LocalDateTime.now();
        settings.updateById(setting);
    }

    @Override
    public PageResult<AccountAdminView> accounts(String keyword, PageQuery page) {
        String pattern =
                keyword == null || keyword.isBlank()
                        ? null
                        : "%"
                                + keyword.strip()
                                        .replace("!", "!!")
                                        .replace("%", "!%")
                                        .replace("_", "!_")
                                + "%";
        long total = students.learnerAccountCount(pattern);
        if (page.offset() >= total) {
            return PageResult.of(List.of(), total, page);
        }
        return PageResult.of(
                students.learnerAccounts(pattern, page.offset(), page.size()), total, page);
    }

    @Override
    @Transactional
    public AccountAdminView setEnabled(long studentId, boolean enabled) {
        students.lock(studentId);
        Student student = requireStudent(studentId);
        if (students.role(studentId) != null && !"STUDENT".equals(students.role(studentId))) {
            throw ApiException.conflict("不可通过学员管理修改其他角色账号");
        }
        AccountSetting setting = mutableSetting(studentId);
        if (setting.enabled != enabled) {
            setting.enabled = enabled;
            setting.sessionVersion++;
            setting.updatedAt = LocalDateTime.now();
            settings.updateById(setting);
        }
        return adminView(student);
    }

    private Student requireStudent(long id) {
        Student student = students.selectById(id);
        if (student == null) {
            throw ApiException.missing("学员不存在");
        }
        return student;
    }

    private AccountSetting mutableSetting(long id) {
        AccountSetting setting = settings.selectById(id);
        if (setting == null) {
            setting = newSetting(id);
            settings.insert(setting);
        }
        return setting;
    }

    private AccountSetting newSetting(long id) {
        AccountSetting setting = new AccountSetting();
        setting.studentId = id;
        setting.enabled = true;
        setting.sessionVersion = 0;
        setting.bio = "";
        setting.learningGoal = "";
        setting.createdAt = LocalDateTime.now();
        setting.updatedAt = setting.createdAt;
        return setting;
    }

    private StudentProfile toProfile(Student student) {
        String role = students.role(student.id);
        return new StudentProfile(
                student.id,
                student.username,
                student.displayName,
                student.phone,
                student.email,
                role == null ? "STUDENT" : role);
    }

    private AccountAdminView adminView(Student student) {
        AccountSetting setting = settings.selectById(student.id);
        return new AccountAdminView(
                student.id,
                student.username,
                student.displayName,
                student.email,
                student.phone,
                setting == null || Boolean.TRUE.equals(setting.enabled),
                setting == null ? null : setting.lastLoginAt,
                setting == null ? null : setting.createdAt);
    }
}
