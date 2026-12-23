package cn.xuetu.assistant.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cn.xuetu.assistant.service.impl.StaffActionRegistryImpl;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;

class StaffActionRegistryTest {
    @Test
    void roleMismatchCannotConsumeConfirmationToken() {
        AuthService auth = mock(AuthService.class);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        var registry =
                new StaffActionRegistryImpl(auth, redis, null, null, null, null, null, null, null);
        when(auth.role(1L)).thenReturn("STUDENT");
        ApiException error =
                assertThrows(ApiException.class, () -> registry.confirm(1L, "ADMIN", "sample"));
        assertEquals(HttpStatus.FORBIDDEN, error.status());
        verifyNoInteractions(redis);
    }
}
