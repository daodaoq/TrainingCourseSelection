package cn.xuetu.common.dto;

import cn.xuetu.common.exception.ApiException;

public record PageQuery(int page, int size) {
    public PageQuery {
        if (page < 1 || size < 1 || size > 100) {
            throw ApiException.bad("分页参数无效，页码须大于 0，每页最多 100 条");
        }
    }

    public long offset() {
        return (long) (page - 1) * size;
    }
}
