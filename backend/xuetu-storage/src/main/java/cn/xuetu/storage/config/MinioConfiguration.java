package cn.xuetu.storage.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfiguration {
    @Bean
    MinioClient minioClient(
            @Value("${app.storage.endpoint}") String endpoint,
            @Value("${app.storage.access-key}") String key,
            @Value("${app.storage.secret-key}") String secret) {
        MinioClient client =
                MinioClient.builder().endpoint(endpoint).credentials(key, secret).build();
        client.setTimeout(5000, 15000, 15000);
        return client;
    }
}
