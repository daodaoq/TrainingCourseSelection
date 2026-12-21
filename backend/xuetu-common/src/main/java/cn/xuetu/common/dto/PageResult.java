package cn.xuetu.common.dto;

import java.util.List;

public record PageResult<T>(List<T> items, long total, int page, int size, long totalPages) {
    public static <T> PageResult<T> of(List<T> items, long total, PageQuery query) {
        return new PageResult<>(
                List.copyOf(items),
                total,
                query.page(),
                query.size(),
                (total + query.size() - 1) / query.size());
    }

    public static <T> PageResult<T> slice(List<T> items, PageQuery query) {
        long from = Math.min(query.offset(), items.size());
        long to = Math.min(from + query.size(), items.size());
        return of(items.subList((int) from, (int) to), items.size(), query);
    }
}
