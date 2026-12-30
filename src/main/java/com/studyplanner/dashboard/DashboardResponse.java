package com.studyplanner.dashboard;

import java.util.List;

public record DashboardResponse(long allTasks, long finishedTasks, long overdueTasks,
                                List<CourseTaskCount> courses) {
}
