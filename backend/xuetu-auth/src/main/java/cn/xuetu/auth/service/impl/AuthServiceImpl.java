package cn.xuetu.auth.service.impl;

import cn.xuetu.auth.dto.LoginResult;
import cn.xuetu.auth.dto.SessionAccount;
import cn.xuetu.auth.dto.StudentProfile;
import cn.xuetu.auth.entity.AccountSetting;
import cn.xuetu.auth.entity.Student;
import cn.xuetu.auth.mapper.AccountSettingMapper;
import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.auth.security.PasswordCodec;
import cn.xuetu.auth.security.RequestRateLimiter;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.exception.ApiException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Objects;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class AuthServiceImpl implements AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final StudentMapper students;
    private final AccountSettingMapper settings;
    private final StringRedisTemplate redis;
    private final RequestRateLimiter rateLimiter;
    private final TransactionTemplate transactions;

    public AuthServiceImpl(
            StudentMapper students,
            AccountSettingMapper settings,
            StringRedisTemplate redis,
            RequestRateLimiter rateLimiter,
            PlatformTransactionManager transactionManager) {
        this.students = students;
        this.settings = settings;
        this.redis = redis;
        this.rateLimiter = rateLimiter;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    @Override
    public LoginResult login(String username, String password) {
        Student snapshot = students.selectOne(new QueryWrapper<Student>().eq("username", username));
        if (snapshot == null) {
            throw badCredentials();
        }
        rateLimiter.check("login-account", Long.toString(snapshot.id), 10, Duration.ofMinutes(1));

        // Expensive password verification does not hold a database lock or connection.
        if (!PasswordCodec.matches(password, snapshot.passwordSalt, snapshot.passwordHash)) {
            throw badCredentials();
        }
        LoginState state =
                Objects.requireNonNull(transactions.execute(status -> recordLogin(snapshot)));

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redis.opsForValue()
                .set(
                        sessionKey(token),
                        state.profile().id() + ":" + state.version(),
                        Duration.ofDays(7));
        return new LoginResult(token, state.profile());
    }

    private LoginState recordLogin(Student snapshot) {
        Student student = students.lockStudent(snapshot.id);
        // A concurrent password change must invalidate the verified snapshot.
        if (student == null
                || !Objects.equals(student.passwordSalt, snapshot.passwordSalt)
                || !Objects.equals(student.passwordHash, snapshot.passwordHash)) {
            throw badCredentials();
        }
        AccountSetting setting = settings.lock(student.id);
        if (setting != null && !Boolean.TRUE.equals(setting.enabled)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "该账号已停用，请联系教务");
        }
        LocalDateTime now = LocalDateTime.now();
        if (setting == null) {
            setting = new AccountSetting();
            setting.studentId = student.id;
            setting.enabled = true;
            setting.sessionVersion = 0;
            setting.createdAt = now;
            setting.updatedAt = now;
            setting.lastLoginAt = now;
            settings.insert(setting);
        } else {
            setting.lastLoginAt = now;
            settings.updateById(setting);
        }
        return new LoginState(toProfile(student), setting.sessionVersion);
    }

    @Override
    public SessionAccount authenticate(String token) {
        if (token == null || token.length() < 20 || token.length() > 128) {
            throw ApiException.unauthorized();
        }
        String key = sessionKey(token);
        String value = redis.opsForValue().get(key);
        if (value == null) {
            throw ApiException.unauthorized();
        }
        String[] parts = value.split(":", 2);
        long id;
        int version;
        try {
            id = Long.parseLong(parts[0]);
            version = parts.length == 1 ? 0 : Integer.parseInt(parts[1]);
        } catch (NumberFormatException exception) {
            redis.delete(key);
            throw ApiException.unauthorized();
        }
        SessionAccount account = students.sessionAccount(id);
        if (account == null || !account.enabled() || account.sessionVersion() != version) {
            redis.delete(key);
            throw ApiException.unauthorized();
        }
        return account;
    }

    @Override
    public void logout(String token) {
        if (token != null) {
            redis.delete(sessionKey(token));
        }
    }

    @Override
    public StudentProfile profile(long id) {
        Student student = students.selectById(id);
        if (student == null) {
            throw ApiException.unauthorized();
        }
        return toProfile(student);
    }

    @Override
    public String role(long id) {
        String role = students.role(id);
        return role == null ? "STUDENT" : role;
    }

    private StudentProfile toProfile(Student student) {
        return new StudentProfile(
                student.id,
                student.username,
                student.displayName,
                student.phone,
                student.email,
                role(student.id));
    }

    private ApiException badCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "账号或密码错误");
    }

    private static String sessionKey(String token) {
        try {
            String digest =
                    HexFormat.of()
                            .formatHex(
                                    MessageDigest.getInstance("SHA-256")
                                            .digest(token.getBytes(StandardCharsets.UTF_8)));
            return "xuetu:session:" + digest;
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record LoginState(StudentProfile profile, int version) {}
}
