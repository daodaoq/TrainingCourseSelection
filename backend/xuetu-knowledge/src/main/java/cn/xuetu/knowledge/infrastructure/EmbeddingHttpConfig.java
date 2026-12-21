package cn.xuetu.knowledge.infrastructure;

import com.openai.core.Timeout;
import java.time.Duration;
import org.springframework.ai.openai.http.okhttp.OpenAiHttpClientBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EmbeddingHttpConfig {
    @Bean
    OpenAiHttpClientBuilderCustomizer embeddingTimeouts() {
        return builder ->
                builder.timeout(
                        Timeout.builder()
                                .connect(Duration.ofSeconds(5))
                                .read(Duration.ofSeconds(20))
                                .write(Duration.ofSeconds(10))
                                .request(Duration.ofSeconds(25))
                                .build());
    }
}
