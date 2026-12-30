package com.studyplanner.task;

import java.time.LocalDate;

public record TaskResponse(Long id, String title, String description,
                           LocalDate dueDate, Priority priority, TaskStatus status,
                           Integer estimatedHours) {

    public static TaskResponse from(Task task) {
        return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(),
                task.getDueDate(), task.getPriority(), task.getStatus(),
                task.getEstimatedHours());
    }
}
