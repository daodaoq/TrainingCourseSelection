package cn.xuetu.teaching.application.impl;

import cn.xuetu.teaching.application.TeachingCenterFacade;
import cn.xuetu.teaching.dto.LessonView;
import cn.xuetu.teaching.dto.TeachingCenterView;
import cn.xuetu.teaching.service.TeachingService;
import org.springframework.stereotype.Component;

@Component
public class TeachingCenterFacadeImpl implements TeachingCenterFacade {
    private final TeachingService teaching;

    public TeachingCenterFacadeImpl(TeachingService teaching) {
        this.teaching = teaching;
    }

    @Override
    public TeachingCenterView overview(long studentId) {
        var tracks = teaching.tracks(studentId);
        long completed =
                tracks.stream()
                        .flatMap(t -> t.lessons().stream())
                        .filter(LessonView::completed)
                        .count();
        long available =
                tracks.stream()
                        .flatMap(t -> t.lessons().stream())
                        .filter(LessonView::canCheckIn)
                        .count();
        long pending =
                tracks.stream()
                        .flatMap(t -> t.assignments().stream())
                        .filter(a -> a.submission() == null && a.canSubmit())
                        .count();
        return new TeachingCenterView(
                tracks.size(),
                completed,
                available,
                pending,
                teaching.certificates(studentId).size(),
                tracks);
    }
}
