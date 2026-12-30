package com.studyplanner.dashboard;

import com.studyplanner.task.Task;
import com.studyplanner.task.TaskStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Every method runs a COUNT query, so the tasks are counted by the database. */
public interface DashboardRepository extends Repository<Task, Long> {

    long countByUserUsername(String username);

    long countByUserUsernameAndStatus(String username, TaskStatus status);

    /** Overdue tasks: the deadline is before the date and the status is not DONE. */
    long countByUserUsernameAndDueDateBeforeAndStatusNot(String username, LocalDate date, TaskStatus status);

    /** LEFT JOIN also returns courses without tasks, with the number 0. */
    @Query("""
            SELECT new com.studyplanner.dashboard.CourseTaskCount(c.id, c.name, COUNT(t))
            FROM Course c
            LEFT JOIN Task t ON t.course = c
            WHERE c.user.username = :username
            GROUP BY c.id, c.name
            ORDER BY c.name ASC, c.id ASC
            """)
    List<CourseTaskCount> countTasksInCourses(String username);
}
