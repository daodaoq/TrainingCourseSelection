package cn.xuetu.auth.dto;

/** Current account state, read together with its role for every authenticated request. */
public record SessionAccount(long id, String role, boolean enabled, int sessionVersion) {}
