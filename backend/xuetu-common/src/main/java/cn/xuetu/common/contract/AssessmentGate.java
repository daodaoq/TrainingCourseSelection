package cn.xuetu.common.contract;

/** Required assessments are checked before a learning certificate is issued. */
public interface AssessmentGate {
    String certificateRestriction(long studentId, long classId);
}
