package cn.xuetu.planning.domain;

import cn.xuetu.catalog.entity.Course;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Scores only real catalog text; no model-generated course identifiers enter a plan. */
public final class CourseMatcher {
    private static final Pattern WORD = Pattern.compile("[a-z0-9+#.]{2,}|[\\p{IsHan}]{2,}");
    private static final Set<String> COMMON =
            Set.of("学习", "课程", "提升", "希望", "想要", "计划", "技能", "基础", "想学", "目标", "培训");

    private CourseMatcher() {}

    public static int relevance(String goal, Course course) {
        Set<String> tokens = new HashSet<>();
        var matcher = WORD.matcher(goal.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String word = matcher.group();
            if (Character.UnicodeScript.of(word.codePointAt(0)) == Character.UnicodeScript.HAN) {
                for (int i = 0; i + 1 < word.length(); i++) {
                    tokens.add(word.substring(i, i + 2));
                }
            } else {
                tokens.add(word);
            }
        }
        tokens.removeAll(COMMON);
        String title = (course.title + " " + course.category).toLowerCase(Locale.ROOT);
        String content =
                (course.summary
                                + " "
                                + course.description
                                + " "
                                + course.syllabus
                                + " "
                                + course.audience)
                        .toLowerCase(Locale.ROOT);
        int score = 0;
        for (String token : tokens) {
            if (title.contains(token)) {
                score += 6;
            } else if (content.contains(token)) {
                score += 2;
            }
        }
        return score;
    }
}
