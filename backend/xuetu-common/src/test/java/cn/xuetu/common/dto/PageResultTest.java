package cn.xuetu.common.dto;

import static org.junit.jupiter.api.Assertions.*;

import cn.xuetu.common.exception.ApiException;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageResultTest {
    @Test
    void returnsCorrectBoundariesAndEmptyOutOfRangePage() {
        var values = List.of(1, 2, 3, 4, 5);
        var second = PageResult.slice(values, new PageQuery(2, 2));
        assertEquals(List.of(3, 4), second.items());
        assertEquals(3, second.totalPages());
        assertEquals(List.of(), PageResult.slice(values, new PageQuery(4, 2)).items());
        assertThrows(ApiException.class, () -> new PageQuery(0, 10));
        assertThrows(ApiException.class, () -> new PageQuery(1, 101));
    }
}
