package cn.xuetu.instructor.service.impl;

import cn.xuetu.auth.entity.AccountSetting;
import cn.xuetu.auth.entity.Student;
import cn.xuetu.auth.mapper.AccountSettingMapper;
import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.auth.security.PasswordCodec;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.mapper.TrainingClassMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.instructor.dto.InstructorCreateRequest;
import cn.xuetu.instructor.dto.InstructorUpdateRequest;
import cn.xuetu.instructor.dto.InstructorView;
import cn.xuetu.instructor.entity.Instructor;
import cn.xuetu.instructor.entity.InstructorClass;
import cn.xuetu.instructor.mapper.InstructorClassMapper;
import cn.xuetu.instructor.mapper.InstructorMapper;
import cn.xuetu.instructor.service.InstructorScheduleService;
import cn.xuetu.instructor.service.InstructorService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstructorServiceImpl implements InstructorService {
    private final InstructorMapper instructors;
    private final InstructorClassMapper links;
    private final StudentMapper students;
    private final AccountSettingMapper settings;
    private final TrainingClassMapper classes;
    private final CatalogService catalog;
    private final InstructorScheduleService schedule;

    public InstructorServiceImpl(
            InstructorMapper instructors,
            InstructorClassMapper links,
            StudentMapper students,
            AccountSettingMapper settings,
            TrainingClassMapper classes,
            CatalogService catalog,
            InstructorScheduleService schedule) {
        this.instructors = instructors;
        this.links = links;
        this.students = students;
        this.settings = settings;
        this.classes = classes;
        this.catalog = catalog;
        this.schedule = schedule;
    }

    @Override
    public List<InstructorView> list() {
        return instructors.selectList(new QueryWrapper<Instructor>().orderByAsc("id")).stream()
                .map(this::view)
                .toList();
    }

    @Override
    @Transactional
    public InstructorView create(InstructorCreateRequest request) {
        Student account = new Student();
        account.username = request.username().toLowerCase(java.util.Locale.ROOT);
        account.displayName = request.displayName();
        account.phone = request.phone();
        account.email = request.email();
        account.passwordSalt = PasswordCodec.newSalt();
        account.passwordHash = PasswordCodec.encode(request.password(), account.passwordSalt);
        try {
            students.insert(account);
        } catch (DuplicateKeyException exception) {
            throw ApiException.conflict("登录账号已存在");
        }
        instructors.addTeacherRole(account.id);
        AccountSetting setting = new AccountSetting();
        setting.studentId = account.id;
        setting.enabled = true;
        setting.sessionVersion = 0;
        setting.createdAt = LocalDateTime.now();
        setting.updatedAt = setting.createdAt;
        settings.insert(setting);
        Instructor teacher = new Instructor();
        teacher.accountId = account.id;
        teacher.displayName = account.displayName;
        teacher.specialty = request.specialty();
        teacher.bio = request.bio() == null ? "" : request.bio();
        teacher.status = "ACTIVE";
        teacher.createdAt = LocalDateTime.now();
        teacher.updatedAt = teacher.createdAt;
        instructors.insert(teacher);
        return view(teacher);
    }

    @Override
    @Transactional
    public InstructorView update(long id, InstructorUpdateRequest request) {
        var teacher = locked(id);
        if (!teacher.displayName.equals(request.displayName())
                && links.selectCount(new QueryWrapper<InstructorClass>().eq("instructor_id", id))
                        > 0) {
            throw ApiException.conflict("讲师已有授课班级，请先解除分配再修改姓名");
        }
        students.lock(teacher.accountId);
        var account = students.selectById(teacher.accountId);
        account.displayName = request.displayName();
        account.email = request.email();
        account.phone = request.phone();
        students.updateById(account);
        teacher.displayName = request.displayName();
        teacher.specialty = request.specialty();
        teacher.bio = request.bio() == null ? "" : request.bio();
        teacher.updatedAt = LocalDateTime.now();
        instructors.updateById(teacher);
        return view(teacher);
    }

    @Override
    @Transactional
    public InstructorView setActive(long id, boolean active) {
        var teacher = locked(id);
        students.lock(teacher.accountId);
        AccountSetting setting = settings.lock(teacher.accountId);
        if (setting == null) {
            throw ApiException.missing("讲师账号配置不存在");
        }
        if (setting.enabled != active) {
            setting.enabled = active;
            setting.sessionVersion++;
            setting.updatedAt = LocalDateTime.now();
            settings.updateById(setting);
        }
        teacher.status = active ? "ACTIVE" : "INACTIVE";
        teacher.updatedAt = LocalDateTime.now();
        instructors.updateById(teacher);
        return view(teacher);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InstructorView assign(long instructorId, long classId) {
        var training = classes.lock(classId);
        if (training == null) {
            throw ApiException.missing("班级不存在");
        }
        var teacher = locked(instructorId);
        if (!"ACTIVE".equals(teacher.status)) {
            throw ApiException.conflict("讲师已停用，无法分配");
        }
        schedule.checkAssignment(instructorId, classId);
        InstructorClass link = links.selectById(classId);
        if (link == null) {
            link = new InstructorClass();
            link.classId = classId;
            link.instructorId = instructorId;
            link.assignedAt = LocalDateTime.now();
            links.insert(link);
        } else {
            link.instructorId = instructorId;
            link.assignedAt = LocalDateTime.now();
            links.updateById(link);
        }
        training.instructor = teacher.displayName;
        classes.updateById(training);
        return view(teacher);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InstructorView assignUnassigned(long instructorId, long classId) {
        if (classes.lock(classId) == null) {
            throw ApiException.missing("班级不存在");
        }
        var existing = links.lock(classId);
        if (existing != null && existing.instructorId != null) {
            throw ApiException.conflict("班级已有讲师，请通过管理页面调整");
        }
        if ("ENDED".equals(catalog.classView(classId).status())) {
            throw ApiException.conflict("班级已结课");
        }
        return assign(instructorId, classId);
    }

    @Override
    @Transactional
    public void unassign(long classId) {
        var training = classes.lock(classId);
        if (training == null) {
            throw ApiException.missing("班级不存在");
        }
        links.update(
                null,
                new UpdateWrapper<InstructorClass>()
                        .eq("class_id", classId)
                        .set("instructor_id", null));
        training.instructor = "待分配";
        classes.updateById(training);
    }

    @Override
    public InstructorView profile(long accountId) {
        return view(requireInstructor(accountId));
    }

    @Override
    public List<ClassView> myClasses(long accountId) {
        return view(requireInstructor(accountId)).classes();
    }

    @Override
    public void requireClass(long accountId, long classId) {
        var teacher = requireInstructor(accountId);
        var link = links.selectById(classId);
        if (link == null || link.instructorId == null || !link.instructorId.equals(teacher.id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅可访问本人授课班级");
        }
    }

    @Override
    public void requireClassForUpdate(long accountId, long classId) {
        if (classes.lock(classId) == null) {
            throw ApiException.missing("班级不存在");
        }
        var link = links.lock(classId);
        if (link == null || link.instructorId == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅可访问本人授课班级");
        }
        Instructor teacher = locked(link.instructorId);
        if (teacher.accountId != accountId || !"ACTIVE".equals(teacher.status)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅可访问本人授课班级");
        }
    }

    private Instructor requireInstructor(long accountId) {
        Instructor teacher =
                instructors.selectOne(new QueryWrapper<Instructor>().eq("account_id", accountId));
        if (teacher == null || !"ACTIVE".equals(teacher.status)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "讲师账号不可用");
        }
        return teacher;
    }

    private Instructor locked(long id) {
        Instructor teacher = instructors.lock(id);
        if (teacher == null) {
            throw ApiException.missing("讲师不存在");
        }
        return teacher;
    }

    private InstructorView view(Instructor teacher) {
        var account = students.selectById(teacher.accountId);
        var plans =
                links
                        .selectList(
                                new QueryWrapper<InstructorClass>().eq("instructor_id", teacher.id))
                        .stream()
                        .map(link -> catalog.classView(link.classId))
                        .toList();
        return new InstructorView(
                teacher.id,
                teacher.accountId,
                account.username,
                teacher.displayName,
                teacher.specialty,
                teacher.bio,
                account.email,
                account.phone,
                teacher.status,
                plans);
    }
}
