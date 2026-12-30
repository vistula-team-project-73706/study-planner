package com.studyplanner;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.studyplanner.course.CourseRequest;
import com.studyplanner.course.CourseService;
import com.studyplanner.task.*;
import com.studyplanner.user.User;
import com.studyplanner.user.UserRepository;
import java.time.LocalDate;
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
class DashboardApiTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired CourseService courseService;
    @Autowired TaskService taskService;

    @BeforeEach
    void createUsers() {
        users.save(new User("anna", "not-used"));
        users.save(new User("piotr", "not-used"));
    }

    @Test
    void userWithoutTasksGetsZeros() throws Exception {
        mvc.perform(get("/api/dashboard").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allTasks").value(0))
                .andExpect(jsonPath("$.finishedTasks").value(0))
                .andExpect(jsonPath("$.overdueTasks").value(0))
                .andExpect(jsonPath("$.courses.length()").value(0));
    }

    @Test
    void countsFinishedTasks() throws Exception {
        createTask("anna", TaskStatus.DONE, null, null);
        createTask("anna", TaskStatus.DONE, null, null);
        createTask("anna", TaskStatus.IN_PROGRESS, null, null);
        createTask("anna", TaskStatus.TODO, null, null);

        mvc.perform(get("/api/dashboard").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allTasks").value(4))
                .andExpect(jsonPath("$.finishedTasks").value(2));
    }

    @Test
    void countsOnlyUnfinishedTasksWithPastDeadlineAsOverdue() throws Exception {
        LocalDate today = LocalDate.now();
        createTask("anna", TaskStatus.TODO, today.minusDays(1), null);
        createTask("anna", TaskStatus.IN_PROGRESS, today.minusDays(10), null);
        // These four are not overdue.
        createTask("anna", TaskStatus.DONE, today.minusDays(1), null);
        createTask("anna", TaskStatus.TODO, today, null);
        createTask("anna", TaskStatus.TODO, today.plusDays(1), null);
        createTask("anna", TaskStatus.TODO, null, null);

        mvc.perform(get("/api/dashboard").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allTasks").value(6))
                .andExpect(jsonPath("$.overdueTasks").value(2));
    }

    @Test
    void countsTasksInEachCourse() throws Exception {
        Long math = createCourse("anna", "Math");
        createCourse("anna", "Biology");
        createTask("anna", TaskStatus.TODO, null, math);
        createTask("anna", TaskStatus.DONE, null, math);
        createTask("anna", TaskStatus.TODO, null, null);

        mvc.perform(get("/api/dashboard").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allTasks").value(3))
                .andExpect(jsonPath("$.courses.length()").value(2))
                .andExpect(jsonPath("$.courses[0].courseName").value("Biology"))
                .andExpect(jsonPath("$.courses[0].taskCount").value(0))
                .andExpect(jsonPath("$.courses[1].courseId").value(math))
                .andExpect(jsonPath("$.courses[1].courseName").value("Math"))
                .andExpect(jsonPath("$.courses[1].taskCount").value(2));
    }

    @Test
    void doesNotCountDataOfOtherUsers() throws Exception {
        Long secret = createCourse("piotr", "Secret");
        createTask("piotr", TaskStatus.DONE, null, secret);
        createTask("piotr", TaskStatus.TODO, LocalDate.now().minusDays(1), secret);
        createTask("anna", TaskStatus.TODO, null, null);

        mvc.perform(get("/api/dashboard").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allTasks").value(1))
                .andExpect(jsonPath("$.finishedTasks").value(0))
                .andExpect(jsonPath("$.overdueTasks").value(0))
                .andExpect(jsonPath("$.courses.length()").value(0));
    }

    @Test
    void loginIsRequired() throws Exception {
        mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
    }

    private Long createCourse(String username, String name) {
        return courseService.create(new CourseRequest(name), username).id();
    }

    private void createTask(String username, TaskStatus status, LocalDate dueDate, Long courseId) {
        taskService.create(
                new TaskRequest("Task", null, dueDate, Priority.MEDIUM, status, null, courseId), username);
    }
}
