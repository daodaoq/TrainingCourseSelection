package cn.xuetu.warning.dto;

public record WarningCandidate(
        long studentId,
        String studentName,
        long recordId,
        long classId,
        String courseTitle,
        String className,
        String warningType,
        long targetId,
        String severity,
        String detail) {
    public String key() {
        return recordId + ":" + classId + ":" + warningType + ":" + targetId;
    }
}
