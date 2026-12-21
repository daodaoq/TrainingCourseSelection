package cn.xuetu.assessment.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ExamGraderTest {
    @Test
    void multipleChoiceRequiresTheExactSetWithoutDuplicates() {
        assertEquals(25, ExamGrader.score(List.of("A", "C"), List.of("C", "A"), 25));
        assertEquals(0, ExamGrader.score(List.of("A", "C"), List.of("A"), 25));
        assertEquals(0, ExamGrader.score(List.of("A", "C"), List.of("A", "C", "D"), 25));
        assertEquals(0, ExamGrader.score(List.of("A", "C"), List.of("A", "A", "C"), 25));
    }

    @Test
    void unansweredQuestionReceivesNoPoints() {
        assertEquals(0, ExamGrader.score(List.of("B"), List.of(), 10));
        assertEquals(10, ExamGrader.score(List.of("B"), List.of("B"), 10));
    }
}
