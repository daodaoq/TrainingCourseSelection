package cn.xuetu.teaching.dto;

import cn.xuetu.teaching.entity.Assignment;
import cn.xuetu.teaching.entity.Submission;

public record AssignmentView(Assignment assignment, Submission submission, boolean canSubmit) {}
