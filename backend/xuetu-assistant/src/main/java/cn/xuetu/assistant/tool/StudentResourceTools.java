package cn.xuetu.assistant.tool;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.resource.service.CourseResourceService;
import org.springframework.ai.tool.annotation.Tool;

public final class StudentResourceTools {
    private final long student;
    private final BusinessTools trace;
    private final CourseResourceService resources;

    public StudentResourceTools(
            long student, BusinessTools trace, CourseResourceService resources) {
        this.student = student;
        this.trace = trace;
        this.resources = resources;
    }

    @Tool(description = "查询本人已报名课程中已发布的教学资源、课件和练习资料，courseId=0 查询全部，关键词为空不限；返回资源ID与元数据")
    public Object myCourseResources(long courseId, String keyword) {
        return trace.run(
                "本人课程资源",
                () ->
                        resources
                                .list(
                                        student,
                                        courseId == 0 ? null : courseId,
                                        null,
                                        null,
                                        keyword,
                                        null,
                                        new PageQuery(1, 30))
                                .items());
    }
}
