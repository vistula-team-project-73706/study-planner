package com.studyplanner.dashboard;

/** Number of tasks in one course. */
public record CourseTaskCount(Long courseId, String courseName, long taskCount) {
}
