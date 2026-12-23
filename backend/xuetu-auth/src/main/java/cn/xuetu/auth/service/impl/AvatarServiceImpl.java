package cn.xuetu.auth.service.impl;

import cn.xuetu.auth.entity.Student;
import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.auth.service.AvatarService;
import cn.xuetu.auth.support.AvatarImage;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.storage.infrastructure.MinioObjectStore;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AvatarServiceImpl implements AvatarService {
    private static final Logger log = LoggerFactory.getLogger(AvatarServiceImpl.class);
    private final StudentMapper accounts;
    private final MinioObjectStore objects;
    private final TransactionTemplate transactions;

    public AvatarServiceImpl(
            StudentMapper accounts, MinioObjectStore objects, PlatformTransactionManager manager) {
        this.accounts = accounts;
        this.objects = objects;
        this.transactions = new TransactionTemplate(manager);
    }

    @Override
    public void upload(long accountId, MultipartFile file) {
        byte[] image = AvatarImage.normalize(file);
        String version = UUID.randomUUID().toString();
        objects.put(key(accountId, version), image, "image/png");

        String previous;
        try {
            previous = transactions.execute(status -> replaceVersion(accountId, version));
        } catch (RuntimeException exception) {
            cleanup(accountId, version);
            throw exception;
        }
        cleanup(accountId, previous);
    }

    @Override
    public byte[] read(long accountId, String version) {
        Student account = accounts.selectById(accountId);
        if (account == null || !Objects.equals(version, account.avatarVersion)) {
            throw ApiException.missing("头像不存在");
        }
        return objects.get(key(accountId, version), AvatarImage.MAX_NORMALIZED_BYTES);
    }

    @Override
    public void remove(long accountId) {
        String previous = transactions.execute(status -> replaceVersion(accountId, null));
        cleanup(accountId, previous);
    }

    private String replaceVersion(long accountId, String version) {
        Student account = accounts.lockStudent(accountId);
        if (account == null) {
            throw ApiException.unauthorized();
        }
        accounts.updateAvatarVersion(accountId, version);
        return account.avatarVersion;
    }

    private void cleanup(long accountId, String version) {
        if (version == null) {
            return;
        }
        try {
            objects.remove(key(accountId, version));
        } catch (RuntimeException exception) {
            log.warn("Unable to remove obsolete avatar for account {}", accountId);
        }
    }

    private String key(long accountId, String version) {
        return "avatars/" + accountId + "/" + version + ".png";
    }
}
