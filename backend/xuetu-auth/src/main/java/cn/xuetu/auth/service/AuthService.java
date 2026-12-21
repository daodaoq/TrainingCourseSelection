package cn.xuetu.auth.service;

import cn.xuetu.auth.dto.LoginResult;
import cn.xuetu.auth.dto.SessionAccount;
import cn.xuetu.auth.dto.StudentProfile;

/** Business service contract. */
public interface AuthService {
    String COOKIE = "xuetu_session";

    LoginResult login(String username, String password);

    SessionAccount authenticate(String token);

    void logout(String token);

    StudentProfile profile(long id);

    String role(long id);
}
