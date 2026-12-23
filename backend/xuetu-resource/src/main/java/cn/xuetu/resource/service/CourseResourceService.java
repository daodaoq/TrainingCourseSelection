package cn.xuetu.resource.service;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.resource.dto.ResourceDownload;
import cn.xuetu.resource.dto.ResourceMetadata;
import cn.xuetu.resource.dto.ResourceOptions;
import cn.xuetu.resource.dto.ResourceView;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface CourseResourceService {
    ResourceOptions options(long account);

    List<ResourceOptions.LessonOption> lessons(long account, long classId);

    PageResult<ResourceView> list(
            long account,
            Long courseId,
            Long classId,
            Long lessonId,
            String keyword,
            String state,
            PageQuery page);

    ResourceView detail(long account, long id);

    ResourceView upload(
            long account,
            long courseId,
            Long classId,
            Long lessonId,
            ResourceMetadata metadata,
            MultipartFile file);

    ResourceView update(long account, long id, ResourceMetadata metadata);

    ResourceView publish(long account, long id);

    ResourceView withdraw(long account, long id);

    void delete(long account, long id);

    ResourceDownload download(long account, long id, boolean preview);
}
