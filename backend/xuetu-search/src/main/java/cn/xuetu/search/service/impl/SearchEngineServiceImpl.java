package cn.xuetu.search.service.impl;

import cn.xuetu.catalog.dto.CourseBrowseQuery;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.catalog.mapper.CourseMapper;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.dto.KnowledgeHit;
import cn.xuetu.knowledge.entity.KnowledgeDocument;
import cn.xuetu.knowledge.infrastructure.TextChunker;
import cn.xuetu.knowledge.mapper.KnowledgeMapper;
import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.service.EventOutbox;
import cn.xuetu.search.dto.IndexDocument;
import cn.xuetu.search.dto.OrderActivity;
import cn.xuetu.search.dto.OrderActivityPage;
import cn.xuetu.search.infrastructure.ElasticsearchStore;
import cn.xuetu.search.mapper.OrderActivityMapper;
import cn.xuetu.search.service.SearchEngineService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SearchEngineServiceImpl implements SearchEngineService {
    private static final Logger log = LoggerFactory.getLogger(SearchEngineServiceImpl.class);
    private final ElasticsearchStore es;
    private final CourseMapper courses;
    private final KnowledgeMapper documents;
    private final OrderActivityMapper activities;
    private final EventOutbox outbox;
    private final String courseIndex;
    private final String knowledgeIndex;
    private final String orderIndex;
    private final AtomicLong courseQueries = new AtomicLong();
    private final AtomicLong knowledgeQueries = new AtomicLong();
    private final AtomicLong orderQueries = new AtomicLong();
    private volatile boolean courseReady;
    private volatile boolean knowledgeReady;
    private volatile boolean orderReady;
    private volatile LocalDateTime lastSyncAt;

    public SearchEngineServiceImpl(
            ElasticsearchStore es,
            CourseMapper courses,
            KnowledgeMapper documents,
            OrderActivityMapper activities,
            EventOutbox outbox,
            @Value("${app.search.index}") String courseIndex,
            @Value("${app.search.knowledge-index}") String knowledgeIndex,
            @Value("${app.search.order-index}") String orderIndex) {
        this.es = es;
        this.courses = courses;
        this.documents = documents;
        this.activities = activities;
        this.outbox = outbox;
        this.courseIndex = indexName(courseIndex);
        this.knowledgeIndex = indexName(knowledgeIndex);
        this.orderIndex = indexName(orderIndex);
        if (List.of(courseIndex, knowledgeIndex, orderIndex).stream().distinct().count() != 3) {
            throw new IllegalArgumentException("Search indexes must have distinct names");
        }
    }

    private String indexName(String value) {
        if (!value.matches("xuetu_[a-z0-9_-]{1,70}")) {
            throw new IllegalArgumentException("Search index must have a xuetu_ prefix");
        }
        return value;
    }

    @Scheduled(initialDelay = 1500, fixedDelay = 20000)
    public synchronized void recover() {
        try {
            if (!courseReady) {
                rebuildCourses();
            }
            if (!knowledgeReady) {
                rebuildKnowledge();
            }
            if (!orderReady) {
                rebuildOrders();
            }
        } catch (RuntimeException exception) {
            log.warn("Search index recovery deferred: {}", exception.getMessage());
        }
    }

    public synchronized void rebuildAll() {
        courseReady = false;
        knowledgeReady = false;
        orderReady = false;
        try {
            rebuildCourses();
            rebuildKnowledge();
            rebuildOrders();
        } catch (RuntimeException exception) {
            log.warn("Search index rebuild failed: {}", exception.getClass().getSimpleName());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Elasticsearch 暂不可用");
        }
    }

    private void rebuildCourses() {
        courseReady = false;
        ensureCourse();
        es.deleteMatching(courseIndex, Map.of("match_all", Map.of()));
        es.bulk(courseIndex, courses.selectList(null).stream().map(this::courseDocument).toList());
        es.refresh(courseIndex);
        courseReady = true;
        lastSyncAt = LocalDateTime.now();
    }

    private void rebuildKnowledge() {
        knowledgeReady = false;
        ensureKnowledge();
        es.deleteMatching(knowledgeIndex, Map.of("match_all", Map.of()));
        long cursor = 0;
        while (true) {
            var rows =
                    documents.selectList(
                            new QueryWrapper<KnowledgeDocument>()
                                    .eq("index_state", KnowledgeDocument.READY)
                                    .gt("id", cursor)
                                    .orderByAsc("id")
                                    .last("LIMIT 25"));
            if (rows.isEmpty()) {
                break;
            }
            for (KnowledgeDocument row : rows) {
                es.bulk(knowledgeIndex, knowledgeDocuments(row));
            }
            cursor = rows.get(rows.size() - 1).id;
        }
        es.refresh(knowledgeIndex);
        knowledgeReady = true;
        lastSyncAt = LocalDateTime.now();
    }

    private void rebuildOrders() {
        orderReady = false;
        ensureOrder();
        es.deleteMatching(orderIndex, Map.of("match_all", Map.of()));
        long cursor = 0;
        while (true) {
            var rows = activities.after(cursor);
            if (rows.isEmpty()) {
                break;
            }
            es.bulk(orderIndex, rows.stream().map(this::orderDocument).toList());
            cursor = rows.get(rows.size() - 1).id();
        }
        es.refresh(orderIndex);
        orderReady = true;
        lastSyncAt = LocalDateTime.now();
    }

    public synchronized void syncCourse(long id) {
        ensureCourse();
        Course course = courses.selectById(id);
        if (course == null) {
            es.delete(courseIndex, Long.toString(id));
        } else {
            es.put(courseIndex, courseDocument(course));
        }
        lastSyncAt = LocalDateTime.now();
    }

    public synchronized void syncKnowledge(long id) {
        ensureKnowledge();
        es.deleteMatching(knowledgeIndex, Map.of("term", Map.of("documentId", id)));
        var document = documents.selectById(id);
        if (document != null && KnowledgeDocument.READY.equals(document.indexState)) {
            es.bulk(knowledgeIndex, knowledgeDocuments(document));
            es.refresh(knowledgeIndex);
        }
        lastSyncAt = LocalDateTime.now();
    }

    public synchronized void syncOrder(long id) {
        ensureOrder();
        var event = activities.one(id);
        if (event == null) {
            es.delete(orderIndex, Long.toString(id));
        } else {
            es.put(orderIndex, orderDocument(event));
        }
        lastSyncAt = LocalDateTime.now();
    }

    public void markUnavailable(String route) {
        switch (route) {
            case EventRoutes.COURSE_INDEX -> courseReady = false;
            case EventRoutes.KNOWLEDGE_INDEX -> knowledgeReady = false;
            case EventRoutes.ORDER_INDEX -> orderReady = false;
            default -> throw new IllegalArgumentException("Unknown search route");
        }
    }

    @Override
    public Optional<PageResult<Course>> browse(CourseBrowseQuery query) {
        PageQuery page = query.pagination();
        if (!courseReady
                || page.offset() + page.size() > 10000
                || outbox.hasOutstanding(EventRoutes.COURSE_INDEX)) {
            return Optional.empty();
        }
        try {
            List<Map<String, Object>> filters = new ArrayList<>();
            term(filters, "category", query.category());
            term(filters, "level", query.level());
            String sort = query.sort() == null ? "default" : query.sort();
            List<Map<String, Object>> ordering =
                    switch (sort) {
                        case "price_asc" -> List.of(Map.of("price", "asc"), Map.of("id", "asc"));
                        case "price_desc" -> List.of(Map.of("price", "desc"), Map.of("id", "asc"));
                        case "hours_desc" -> List.of(Map.of("hours", "desc"), Map.of("id", "asc"));
                        default ->
                                query.keyword() == null || query.keyword().isBlank()
                                        ? List.of(Map.of("id", "asc"))
                                        : List.of(Map.of("_score", "desc"), Map.of("id", "asc"));
                    };
            var result =
                    es.search(
                            courseIndex,
                            body(
                                    query.keyword(),
                                    List.of("title^4", "summary^2", "audience"),
                                    filters,
                                    ordering,
                                    page.offset(),
                                    page.size()));
            var ids = result.hits().stream().map(hit -> number(hit.source(), "id")).toList();
            Map<Long, Course> found =
                    ids.isEmpty()
                            ? Map.of()
                            : courses.selectByIds(ids).stream()
                                    .collect(
                                            Collectors.toMap(
                                                    course -> course.id, Function.identity()));
            if (found.size() != ids.size() || outbox.hasOutstanding(EventRoutes.COURSE_INDEX)) {
                return Optional.empty();
            }
            courseQueries.incrementAndGet();
            return Optional.of(
                    PageResult.of(ids.stream().map(found::get).toList(), result.total(), page));
        } catch (RuntimeException exception) {
            courseReady = false;
            return Optional.empty();
        }
    }

    @Override
    public Optional<List<KnowledgeHit>> find(long ownerId, String query, int limit) {
        if (!knowledgeReady || outbox.hasOutstanding(EventRoutes.KNOWLEDGE_INDEX)) {
            return Optional.empty();
        }
        try {
            List<Map<String, Object>> filters =
                    List.of(
                            Map.of(
                                    "terms",
                                    Map.of(
                                            "ownerId",
                                            ownerId == 0 ? List.of(0L) : List.of(0L, ownerId))));
            var result =
                    es.search(
                            knowledgeIndex,
                            body(
                                    query,
                                    List.of("title^3", "text^2", "source"),
                                    filters,
                                    List.of(
                                            Map.of("_score", "desc"),
                                            Map.of("documentId", "asc"),
                                            Map.of("chunk", "asc")),
                                    0,
                                    Math.min(30, Math.max(1, limit))));
            if (outbox.hasOutstanding(EventRoutes.KNOWLEDGE_INDEX)) {
                return Optional.empty();
            }
            knowledgeQueries.incrementAndGet();
            return Optional.of(
                    result.hits().stream()
                            .map(
                                    hit ->
                                            new KnowledgeHit(
                                                    number(hit.source(), "documentId"),
                                                    string(hit.source(), "title"),
                                                    string(hit.source(), "source"),
                                                    (int) number(hit.source(), "chunk"),
                                                    hit.score() / (1.0 + hit.score()),
                                                    string(hit.source(), "text")))
                            .toList());
        } catch (RuntimeException exception) {
            knowledgeReady = false;
            return Optional.empty();
        }
    }

    public OrderActivityPage activity(Long owner, String keyword, String type, PageQuery page) {
        if (orderReady
                && page.offset() + page.size() <= 10000
                && !outbox.hasOutstanding(EventRoutes.ORDER_INDEX)) {
            try {
                List<Map<String, Object>> filters = new ArrayList<>();
                if (owner != null) {
                    filters.add(Map.of("term", Map.of("studentId", owner)));
                }
                term(filters, "eventType", type);
                var result =
                        es.search(
                                orderIndex,
                                body(
                                        keyword,
                                        List.of("description^2", "orderNo"),
                                        filters,
                                        List.of(Map.of("createdAt", "desc"), Map.of("id", "desc")),
                                        page.offset(),
                                        page.size()));
                var rows = result.hits().stream().map(hit -> activity(hit.source())).toList();
                if (!outbox.hasOutstanding(EventRoutes.ORDER_INDEX)
                        && rows.stream()
                                .allMatch(row -> owner == null || owner.equals(row.studentId()))) {
                    orderQueries.incrementAndGet();
                    return new OrderActivityPage(
                            "Elasticsearch", PageResult.of(rows, result.total(), page));
                }
            } catch (RuntimeException exception) {
                orderReady = false;
            }
        }
        String pattern =
                keyword == null || keyword.isBlank()
                        ? null
                        : "%"
                                + keyword.strip()
                                        .replace("!", "!!")
                                        .replace("%", "!%")
                                        .replace("_", "!_")
                                + "%";
        String filter = type == null || type.isBlank() ? null : type;
        long total = activities.count(owner, pattern, filter);
        var rows =
                page.offset() >= total
                        ? List.<OrderActivity>of()
                        : activities.page(owner, pattern, filter, page.offset(), page.size());
        return new OrderActivityPage("MySQL", PageResult.of(rows, total, page));
    }

    public Map<String, Object> status() {
        boolean connected = es.healthy();
        return Map.of(
                "ready",
                connected && courseReady && knowledgeReady && orderReady,
                "connected",
                connected,
                "course",
                indexStatus(courseIndex, connected && courseReady, courseQueries.get()),
                "knowledge",
                indexStatus(knowledgeIndex, connected && knowledgeReady, knowledgeQueries.get()),
                "orders",
                indexStatus(orderIndex, connected && orderReady, orderQueries.get()),
                "lastSyncAt",
                lastSyncAt == null ? "" : lastSyncAt.toString());
    }

    private Map<String, Object> indexStatus(String index, boolean ready, long queries) {
        long count = 0;
        if (ready) {
            try {
                count = es.count(index);
            } catch (RuntimeException exception) {
                ready = false;
            }
        }
        return Map.of("name", index, "ready", ready, "documents", count, "queries", queries);
    }

    private Map<String, Object> body(
            String keyword,
            List<String> fields,
            List<Map<String, Object>> filters,
            List<Map<String, Object>> ordering,
            long from,
            int size) {
        Map<String, Object> text = Map.of("match_all", Map.of());
        if (keyword != null && !keyword.isBlank()) {
            String value = keyword.strip();
            String pattern =
                    value.toLowerCase(Locale.ROOT)
                            .replace("\\", "\\\\")
                            .replace("*", "\\*")
                            .replace("?", "\\?");
            text =
                    Map.of(
                            "bool",
                            Map.of(
                                    "should",
                                    List.of(
                                            Map.of(
                                                    "multi_match",
                                                    Map.of(
                                                            "query",
                                                            value,
                                                            "fields",
                                                            fields,
                                                            "operator",
                                                            "and")),
                                            Map.of(
                                                    "multi_match",
                                                    Map.of(
                                                            "query", value, "fields", fields,
                                                            "type", "phrase", "boost", 2)),
                                            Map.of(
                                                    "wildcard",
                                                    Map.of(
                                                            "searchText",
                                                            Map.of(
                                                                    "value",
                                                                    "*" + pattern + "*",
                                                                    "boost",
                                                                    0.2)))),
                                    "minimum_should_match",
                                    1));
        }
        return Map.of(
                "query",
                Map.of("bool", Map.of("must", List.of(text), "filter", filters)),
                "sort",
                ordering,
                "from",
                from,
                "size",
                size,
                "track_total_hits",
                true);
    }

    private void term(List<Map<String, Object>> filters, String field, String value) {
        if (value != null && !value.isBlank()) {
            filters.add(Map.of("term", Map.of(field, value)));
        }
    }

    private void ensureCourse() {
        es.ensure(
                courseIndex,
                Map.of(
                        "id",
                        type("long"),
                        "title",
                        type("text"),
                        "summary",
                        type("text"),
                        "audience",
                        type("text"),
                        "category",
                        type("keyword"),
                        "level",
                        type("keyword"),
                        "price",
                        Map.of("type", "scaled_float", "scaling_factor", 100),
                        "hours",
                        type("integer"),
                        "searchText",
                        type("wildcard")));
    }

    private void ensureKnowledge() {
        es.ensure(
                knowledgeIndex,
                Map.of(
                        "documentId",
                        type("long"),
                        "ownerId",
                        type("long"),
                        "chunk",
                        type("integer"),
                        "title",
                        type("text"),
                        "source",
                        type("text"),
                        "text",
                        type("text"),
                        "searchText",
                        type("wildcard")));
    }

    private void ensureOrder() {
        es.ensure(
                orderIndex,
                Map.of(
                        "id",
                        type("long"),
                        "orderId",
                        type("long"),
                        "orderNo",
                        type("text"),
                        "studentId",
                        type("long"),
                        "eventType",
                        type("keyword"),
                        "description",
                        type("text"),
                        "createdAt",
                        type("date"),
                        "searchText",
                        type("wildcard")));
    }

    private Map<String, String> type(String value) {
        return Map.of("type", value);
    }

    private IndexDocument courseDocument(Course course) {
        return new IndexDocument(
                Long.toString(course.id),
                Map.of(
                        "id",
                        course.id,
                        "title",
                        course.title,
                        "summary",
                        course.summary,
                        "audience",
                        course.audience,
                        "category",
                        course.category,
                        "level",
                        course.level,
                        "price",
                        course.price,
                        "hours",
                        course.hours,
                        "searchText",
                        lower(course.title, course.summary, course.audience, course.category)));
    }

    private List<IndexDocument> knowledgeDocuments(KnowledgeDocument document) {
        var chunks = TextChunker.split(document.body);
        List<IndexDocument> records = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            String text = chunks.get(i);
            records.add(
                    new IndexDocument(
                            document.id + "-" + (i + 1),
                            Map.of(
                                    "documentId",
                                    document.id,
                                    "ownerId",
                                    document.ownerId,
                                    "chunk",
                                    i + 1,
                                    "title",
                                    document.title,
                                    "source",
                                    document.source,
                                    "text",
                                    text,
                                    "searchText",
                                    lower(document.title, document.source, text))));
        }
        return records;
    }

    private IndexDocument orderDocument(OrderActivity event) {
        return new IndexDocument(
                Long.toString(event.id()),
                Map.of(
                        "id",
                        event.id(),
                        "orderId",
                        event.orderId(),
                        "orderNo",
                        event.orderNo(),
                        "studentId",
                        event.studentId(),
                        "eventType",
                        event.eventType(),
                        "description",
                        event.description(),
                        "createdAt",
                        event.createdAt().toString(),
                        "searchText",
                        lower(event.orderNo(), event.description())));
    }

    private OrderActivity activity(Map<String, Object> fields) {
        return new OrderActivity(
                number(fields, "id"),
                number(fields, "orderId"),
                string(fields, "orderNo"),
                number(fields, "studentId"),
                string(fields, "eventType"),
                string(fields, "description"),
                LocalDateTime.parse(string(fields, "createdAt")));
    }

    private long number(Map<String, Object> fields, String name) {
        return ((Number) fields.get(name)).longValue();
    }

    private String string(Map<String, Object> fields, String name) {
        return String.valueOf(fields.get(name));
    }

    private String lower(String... values) {
        return String.join(" ", values).toLowerCase(Locale.ROOT);
    }
}
