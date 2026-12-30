package com.studyplanner.task;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Data sent by the client when creating or updating a task. */
public record TaskRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 100, message = "Title can have at most 100 characters")
        String title,

        @Size(max = 1000, message = "Description can have at most 1000 characters")
        String description,

        LocalDate dueDate,

        @NotNull(message = "Priority is required")
        Priority priority,

        @NotNull(message = "Status is required")
        TaskStatus status,

        @Min(value = 1, message = "Estimated time must be at least 1 hour")
        @Max(value = 100, message = "Estimated time can be at most 100 hours")
        Integer estimatedHours,

        Long courseId) {
}
