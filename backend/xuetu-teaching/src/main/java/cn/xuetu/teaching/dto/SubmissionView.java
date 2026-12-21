package cn.xuetu.teaching.dto;

import cn.xuetu.teaching.entity.Submission;

public record SubmissionView(Submission submission, String studentName) {}
