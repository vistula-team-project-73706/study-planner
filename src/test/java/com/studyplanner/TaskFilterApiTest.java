package com.studyplanner;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.studyplanner.course.CourseRequest;
import com.studyplanner.course.CourseService;
import com.studyplanner.task.*;
import com.studyplanner.user.User;
import com.studyplanner.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskFilterApiTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired CourseService courseService;
    @Autowired TaskService taskService;

    private Long mathId;
    private Long javaId;
    private Long piotrCourseId;

    @BeforeEach
    void setUp() {
        users.save(new User("anna", "not-used"));
        users.save(new User("piotr", "not-used"));

        mathId = courseService.create(new CourseRequest("Math"), "anna").id();
        javaId = courseService.create(new CourseRequest("Java"), "anna").id();
        piotrCourseId = courseService.create(new CourseRequest("Piotr Course"), "piotr").id();

        taskService.create(new TaskRequest("Finish lab report", "Add charts", null,
                Priority.HIGH, TaskStatus.TODO, null, mathId), "anna");
        taskService.create(new TaskRequest("Read lecture notes", "SQL joins", null,
                Priority.MEDIUM, TaskStatus.DONE, null, mathId), "anna");
        taskService.create(new TaskRequest("Build REST API", "Lab report endpoints", null,
                Priority.HIGH, TaskStatus.TODO, null, javaId), "anna");
        taskService.create(new TaskRequest("Finish lab report", null, null,
                Priority.LOW, TaskStatus.TODO, null, piotrCourseId), "piotr");
    }

    @Test
    void filtersBySearchInTitleAndDescription() throws Exception {
        mvc.perform(get("/api/tasks").param("search", "REPORT").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void filtersByStatus() throws Exception {
        mvc.perform(get("/api/tasks").param("status", "DONE").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Read lecture notes"));
    }

    @Test
    void filtersByCourseId() throws Exception {
        mvc.perform(get("/api/tasks").param("courseId", String.valueOf(javaId)).with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Build REST API"));
    }

    @Test
    void combinesMultipleFilters() throws Exception {
        mvc.perform(get("/api/tasks")
                        .param("search", "report")
                        .param("status", "TODO")
                        .param("courseId", String.valueOf(mathId))
                        .with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Finish lab report"));
    }

    @Test
    void searchWithNoMatchesReturnsEmptyList() throws Exception {
        mvc.perform(get("/api/tasks").param("search", "nonexistent").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void filteringByAnotherUsersCourseReturnsEmptyList() throws Exception {
        mvc.perform(get("/api/tasks").param("courseId", String.valueOf(piotrCourseId)).with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}