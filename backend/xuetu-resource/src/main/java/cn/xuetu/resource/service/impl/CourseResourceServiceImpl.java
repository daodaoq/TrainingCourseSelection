package cn.xuetu.resource.service.impl;

import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.resource.domain.ResourceFileRules;
import cn.xuetu.resource.domain.ResourceScope;
import cn.xuetu.resource.dto.ResourceDownload;
import cn.xuetu.resource.dto.ResourceMetadata;
import cn.xuetu.resource.dto.ResourceOptions;
import cn.xuetu.resource.dto.ResourceView;
import cn.xuetu.resource.entity.CourseResource;
import cn.xuetu.resource.mapper.CourseResourceMapper;
import cn.xuetu.resource.mapper.ResourceAccessMapper;
import cn.xuetu.resource.service.CourseResourceService;
import cn.xuetu.storage.infrastructure.MinioObjectStore;
import cn.xuetu.teaching.service.TeachingService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CourseResourceServiceImpl implements CourseResourceService {
    private static final Logger log = LoggerFactory.getLogger(CourseResourceServiceImpl.class);
    private static final Set<String> CATEGORIES = Set.of("DOCUMENT", "VIDEO", "EXERCISE", "OTHER");
    private final CourseResourceMapper resources;
    private final ResourceAccessMapper access;
    private final ResourceScope permission;
    private final CatalogService catalog;
    private final TeachingService teaching;
    private final MinioObjectStore objects;
    private final TransactionTemplate transactions;

    public CourseResourceServiceImpl(
            CourseResourceMapper resources,
            ResourceAccessMapper access,
            ResourceScope permission,
            CatalogService catalog,
            TeachingService teaching,
            MinioObjectStore objects,
            PlatformTransactionManager manager) {
        this.resources = resources;
        this.access = access;
        this.permission = permission;
        this.catalog = catalog;
        this.teaching = teaching;
        this.objects = objects;
        this.transactions = new TransactionTemplate(manager);
    }

    @Override
    public ResourceOptions options(long account) {
        var scope = permission.current(account);
        var courses =
                catalog.search(null, null, null).stream()
                        .filter(c -> scope.admin() || scope.courses().contains(c.id))
                        .map(c -> new ResourceOptions.CourseOption(c.id, c.title))
                        .toList();
        var classes =
                catalog.plans(null, null, null, null).stream()
                        .filter(c -> scope.admin() || scope.classes().contains(c.id()))
                        .map(c -> new ResourceOptions.ClassOption(c.id(), c.courseId(), c.name()))
                        .toList();
        return new ResourceOptions(courses, classes);
    }

    @Override
    public List<ResourceOptions.LessonOption> lessons(long account, long classId) {
        var scope = permission.current(account);
        if (!scope.admin() && !scope.classes().contains(classId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无权访问该班级");
        }
        return teaching.adminPlan(classId).lessons().stream()
                .map(l -> new ResourceOptions.LessonOption(l.id, l.title))
                .toList();
    }

    @Override
    public PageResult<ResourceView> list(
            long account,
            Long courseId,
            Long classId,
            Long lessonId,
            String keyword,
            String state,
            PageQuery page) {
        var scope = permission.current(account);
        if (!scope.admin() && scope.classes().isEmpty() && scope.courses().isEmpty()) {
            return PageResult.of(List.of(), 0, page);
        }
        var filter = new QueryWrapper<CourseResource>().ne("state", "DELETING");
        if (!scope.admin()) {
            filter.and(
                    q -> {
                        if (!scope.classes().isEmpty()) {
                            q.in("class_id", scope.classes());
                            if (!scope.courses().isEmpty()) {
                                q.or();
                            }
                        }
                        if (!scope.courses().isEmpty()) {
                            q.nested(
                                    w ->
                                            w.isNull("class_id")
                                                    .in("course_id", scope.courses())
                                                    .eq("state", "PUBLISHED"));
                        }
                    });
        }
        if (scope.student()) {
            filter.eq("state", "PUBLISHED");
        }
        if (courseId != null) {
            filter.eq("course_id", courseId);
        }
        if (classId != null) {
            long classCourse = catalog.trainingClass(classId).courseId;
            filter.and(
                    q ->
                            q.eq("class_id", classId)
                                    .or(w -> w.isNull("class_id").eq("course_id", classCourse)));
        }
        if (lessonId != null) {
            filter.eq("lesson_id", lessonId);
        }
        if (keyword != null && !keyword.isBlank()) {
            filter.and(
                    q ->
                            q.like("title", keyword.strip())
                                    .or()
                                    .like("original_name", keyword.strip()));
        }
        if (state != null && !state.isBlank()) {
            if (!Set.of("DRAFT", "PUBLISHED", "WITHDRAWN").contains(state)) {
                throw ApiException.bad("资源状态无效");
            }
            filter.eq("state", state);
        }
        long count = resources.selectCount(filter);
        if (page.offset() >= count) {
            return PageResult.of(List.of(), count, page);
        }
        var rows =
                resources.selectList(
                        filter.orderByDesc("updated_at", "id")
                                .last("LIMIT " + page.size() + " OFFSET " + page.offset()));
        return PageResult.of(rows.stream().map(r -> view(account, scope, r)).toList(), count, page);
    }

    @Override
    public ResourceView detail(long account, long id) {
        var scope = permission.current(account);
        return view(account, scope, readable(scope, id));
    }

    @Override
    public ResourceView upload(
            long account,
            long courseId,
            Long classId,
            Long lessonId,
            ResourceMetadata metadata,
            MultipartFile file) {
        permission.validateScope(account, courseId, classId, lessonId, false);
        validate(metadata);
        byte[] bytes = ResourceFileRules.content(file);
        CourseResource resource = new CourseResource();
        resource.courseId = courseId;
        resource.classId = classId;
        resource.lessonId = lessonId;
        resource.uploadedBy = account;
        assignMetadata(resource, metadata);
        resource.originalName = ResourceFileRules.name(file.getOriginalFilename());
        resource.mediaType = ResourceFileRules.mediaType(resource.originalName, bytes);
        resource.objectKey = "course-resources/" + courseId + "/" + UUID.randomUUID();
        resource.sizeBytes = (long) bytes.length;
        resource.sha256 = ResourceFileRules.sha256(bytes);
        resource.state = "DRAFT";
        resource.createdAt = LocalDateTime.now();
        resource.updatedAt = resource.createdAt;
        objects.put(resource.objectKey, bytes, resource.mediaType);
        try {
            transactions.executeWithoutResult(
                    status -> {
                        permission.validateScope(account, courseId, classId, lessonId, true);
                        resources.insert(resource);
                    });
        } catch (RuntimeException exception) {
            try {
                objects.remove(resource.objectKey);
            } catch (RuntimeException cleanup) {
                log.warn("Resource upload compensation failed");
            }
            throw exception;
        }
        return detail(account, resource.id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ResourceView update(long account, long id, ResourceMetadata metadata) {
        validate(metadata);
        var row = locked(account, id);
        if ("PUBLISHED".equals(row.state)) {
            throw ApiException.conflict("请先撤回资源再编辑");
        }
        assignMetadata(row, metadata);
        row.updatedAt = LocalDateTime.now();
        resources.updateById(row);
        return view(account, permission.current(account), row);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ResourceView publish(long account, long id) {
        var row = locked(account, id);
        if (!Set.of("DRAFT", "WITHDRAWN").contains(row.state)) {
            throw ApiException.conflict("该资源当前不可发布");
        }
        row.state = "PUBLISHED";
        row.publishedAt = LocalDateTime.now();
        row.updatedAt = row.publishedAt;
        resources.updateById(row);
        return view(account, permission.current(account), row);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ResourceView withdraw(long account, long id) {
        var row = locked(account, id);
        if (!"PUBLISHED".equals(row.state)) {
            throw ApiException.conflict("资源尚未发布");
        }
        row.state = "WITHDRAWN";
        row.updatedAt = LocalDateTime.now();
        resources.updateById(row);
        return view(account, permission.current(account), row);
    }

    @Override
    public void delete(long account, long id) {
        var row =
                Objects.requireNonNull(
                        transactions.execute(
                                status -> {
                                    var resource = locked(account, id);
                                    if ("PUBLISHED".equals(resource.state)) {
                                        throw ApiException.conflict("请先撤回资源再删除");
                                    }
                                    resource.state = "DELETING";
                                    resource.updatedAt = LocalDateTime.now();
                                    resources.updateById(resource);
                                    return resource;
                                }));
        cleanup(row);
    }

    @Override
    public ResourceDownload download(long account, long id, boolean preview) {
        var scope = permission.current(account);
        var row = readable(scope, id);
        if (preview && !ResourceFileRules.previewable(row.mediaType)) {
            throw ApiException.bad("该格式不支持在线预览，请下载查看");
        }
        byte[] bytes = objects.get(row.objectKey, row.sizeBytes);
        if (bytes.length != row.sizeBytes || !row.sha256.equals(ResourceFileRules.sha256(bytes))) {
            throw ApiException.conflict("资源完整性校验失败");
        }
        if (scope.student()) {
            access.record(id, account);
        }
        return new ResourceDownload(row.originalName, row.mediaType, bytes);
    }

    private CourseResource readable(ResourceScope.Scope scope, long id) {
        var row = resources.selectById(id);
        if (row == null || !scope.reads(row)) {
            throw ApiException.missing("课程资源不存在或不可访问");
        }
        return row;
    }

    private CourseResource locked(long account, long id) {
        var row = resources.lock(id);
        if (row == null || "DELETING".equals(row.state)) {
            throw ApiException.missing("课程资源不存在");
        }
        var scope = permission.current(account);
        if (!scope.manages(row)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无权管理该资源");
        }
        permission.validateScope(account, row.courseId, row.classId, row.lessonId, true);
        return row;
    }

    private void validate(ResourceMetadata metadata) {
        if (metadata == null
                || metadata.title() == null
                || metadata.title().isBlank()
                || metadata.title().length() > 160
                || (metadata.description() != null && metadata.description().length() > 1000)
                || metadata.category() == null
                || !CATEGORIES.contains(metadata.category())) {
            throw ApiException.bad("资源标题、分类或说明无效");
        }
    }

    private void assignMetadata(CourseResource row, ResourceMetadata metadata) {
        row.title = metadata.title().strip();
        row.description = metadata.description() == null ? "" : metadata.description().strip();
        row.category = metadata.category();
    }

    private ResourceView view(long account, ResourceScope.Scope scope, CourseResource row) {
        String className = row.classId == null ? "课程通用" : catalog.classView(row.classId).name();
        String lessonTitle =
                row.lessonId == null
                        ? ""
                        : teaching.adminPlan(row.classId).lessons().stream()
                                .filter(l -> l.id.equals(row.lessonId))
                                .map(l -> l.title)
                                .findFirst()
                                .orElse("");
        boolean manages = scope.manages(row);
        return new ResourceView(
                row.id,
                row.courseId,
                catalog.course(row.courseId).title,
                row.classId,
                className,
                row.lessonId,
                lessonTitle,
                row.title,
                row.description,
                row.category,
                row.originalName,
                row.mediaType,
                row.sizeBytes,
                row.state,
                ResourceFileRules.previewable(row.mediaType),
                manages,
                scope.student() && access.accessed(row.id, account) > 0,
                manages ? access.readers(row.id) : 0,
                row.createdAt,
                row.publishedAt);
    }

    private void cleanup(CourseResource row) {
        try {
            objects.remove(row.objectKey);
            resources.delete(
                    new QueryWrapper<CourseResource>().eq("id", row.id).eq("state", "DELETING"));
        } catch (RuntimeException exception) {
            log.warn("Course resource cleanup deferred: {}", row.id);
        }
    }

    @Scheduled(initialDelay = 30000, fixedDelay = 30000)
    public void cleanDeletedResources() {
        resources
                .selectList(
                        new QueryWrapper<CourseResource>()
                                .eq("state", "DELETING")
                                .orderByAsc("id")
                                .last("LIMIT 20"))
                .forEach(this::cleanup);
    }
}
