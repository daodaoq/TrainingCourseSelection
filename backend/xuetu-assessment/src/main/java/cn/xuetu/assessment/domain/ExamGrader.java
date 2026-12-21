package cn.xuetu.assessment.domain;

import java.util.HashSet;
import java.util.List;

public final class ExamGrader {
    private ExamGrader() {}

    public static boolean correct(List<String> expected, List<String> submitted) {
        return !submitted.isEmpty()
                && submitted.size() == new HashSet<>(submitted).size()
                && new HashSet<>(expected).equals(new HashSet<>(submitted));
    }

    public static int score(List<String> expected, List<String> submitted, int points) {
        return correct(expected, submitted) ? points : 0;
    }
}
