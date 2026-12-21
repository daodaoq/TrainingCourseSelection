package cn.xuetu.storage.infrastructure;

import cn.xuetu.common.exception.ApiException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import java.io.ByteArrayInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class MinioObjectStore {
    private static final Logger log = LoggerFactory.getLogger(MinioObjectStore.class);
    private final MinioClient client;
    private final String bucket;
    private volatile boolean initialized;

    public MinioObjectStore(MinioClient client, @Value("${app.storage.bucket}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    public String bucket() {
        return bucket;
    }

    public boolean healthy() {
        try {
            ensureBucket();
            return client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        } catch (Exception exception) {
            initialized = false;
            return false;
        }
    }

    private synchronized void ensureBucket() throws Exception {
        if (initialized) {
            return;
        }
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            try {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            } catch (ErrorResponseException exception) {
                if (!"BucketAlreadyOwnedByYou".equals(exception.errorResponse().code())
                        && !"BucketAlreadyExists".equals(exception.errorResponse().code())) {
                    throw exception;
                }
            }
        }
        initialized = true;
    }

    public void put(String key, byte[] content, String contentType) {
        try {
            ensureBucket();
            try (var stream = new ByteArrayInputStream(content)) {
                client.putObject(
                        PutObjectArgs.builder()
                                .bucket(bucket)
                                .object(key)
                                .contentType(contentType)
                                .stream(stream, content.length, -1)
                                .build());
            }
        } catch (Exception exception) {
            throw unavailable(exception);
        }
    }

    public byte[] get(String key, long maxBytes) {
        try {
            ensureBucket();
            try (var stream =
                    client.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build())) {
                byte[] content = stream.readNBytes(Math.toIntExact(maxBytes + 1));
                if (content.length > maxBytes) {
                    throw new ApiException(HttpStatus.CONFLICT, "文件大小与登记记录不一致");
                }
                return content;
            }
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw unavailable(exception);
        }
    }

    public void remove(String key) {
        try {
            ensureBucket();
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception exception) {
            throw unavailable(exception);
        }
    }

    private ApiException unavailable(Exception exception) {
        initialized = false;
        log.warn("MinIO object operation failed: {}", exception.getClass().getSimpleName());
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "文件存储暂不可用，请检查 MinIO");
    }
}
