package cn.xuetu.auth.service;

import org.springframework.web.multipart.MultipartFile;

public interface AvatarService {
    void upload(long accountId, MultipartFile file);

    byte[] read(long accountId, String version);

    void remove(long accountId);
}
