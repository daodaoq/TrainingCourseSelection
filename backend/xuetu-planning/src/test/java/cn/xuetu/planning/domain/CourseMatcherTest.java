package cn.xuetu.planning.domain;

import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.xuetu.catalog.entity.Course;
import org.junit.jupiter.api.Test;

class CourseMatcherTest {
    @Test
    void matchesChineseAndLatinTermsToActualCatalogContent() {
        Course data = course("Python 数据分析", "Pandas、可视化与统计");
        Course finance = course("企业财务", "Excel 成本报表");
        assertTrue(
                CourseMatcher.relevance("希望使用 Python 进行数据分析", data)
                        > CourseMatcher.relevance("希望使用 Python 进行数据分析", finance));
        assertTrue(
                CourseMatcher.relevance("学习 Excel 成本管理", finance)
                        > CourseMatcher.relevance("学习 Excel 成本管理", data));
    }

    private Course course(String title, String syllabus) {
        Course course = new Course();
        course.title = title;
        course.category = "职业培训";
        course.syllabus = syllabus;
        course.summary = "";
        course.description = "";
        course.audience = "";
        return course;
    }
}
