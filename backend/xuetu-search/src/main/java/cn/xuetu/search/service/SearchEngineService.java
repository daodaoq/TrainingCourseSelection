package cn.xuetu.search.service;

import cn.xuetu.catalog.service.CourseSearchGateway;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.knowledge.service.KnowledgeLexicalSearch;
import cn.xuetu.search.dto.OrderActivityPage;
import java.util.Map;

public interface SearchEngineService extends CourseSearchGateway, KnowledgeLexicalSearch {
    void rebuildAll();

    void syncCourse(long id);

    void syncKnowledge(long id);

    void syncOrder(long id);

    void markUnavailable(String route);

    OrderActivityPage activity(Long owner, String keyword, String type, PageQuery page);

    Map<String, Object> status();
}
