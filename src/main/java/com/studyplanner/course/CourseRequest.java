package com.studyplanner.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Data sent by the client when creating or updating a course. */
public record CourseRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name can have at most 100 characters")
        String name) {
}
