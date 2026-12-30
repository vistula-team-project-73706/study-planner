package com.studyplanner.task;

import com.studyplanner.course.Course;
import java.time.LocalDate;

public record TaskResponse(Long id, String title, String description,
                           LocalDate dueDate, Priority priority, TaskStatus status,
                           Integer estimatedHours, Long courseId, String courseName) {

    public static TaskResponse from(Task task) {
        Course course = task.getCourse();
        return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(),
                task.getDueDate(), task.getPriority(), task.getStatus(),
                task.getEstimatedHours(),
                course != null ? course.getId() : null,
                course != null ? course.getName() : null);
    }
}
