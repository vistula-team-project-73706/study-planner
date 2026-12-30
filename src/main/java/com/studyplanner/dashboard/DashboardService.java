package com.studyplanner.dashboard;

import com.studyplanner.task.TaskStatus;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final DashboardRepository dashboard;

    public DashboardService(DashboardRepository dashboard) {
        this.dashboard = dashboard;
    }

    public DashboardResponse getDashboard(String username) {
        return new DashboardResponse(
                dashboard.countByUserUsername(username),
                dashboard.countByUserUsernameAndStatus(username, TaskStatus.DONE),
                dashboard.countByUserUsernameAndDueDateBeforeAndStatusNot(
                        username, LocalDate.now(), TaskStatus.DONE),
                dashboard.countTasksInCourses(username));
    }
}
