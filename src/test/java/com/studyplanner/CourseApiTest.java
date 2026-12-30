package com.studyplanner;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseApiTest {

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
    void createsAndListsOnlyOwnCourses() throws Exception {
        mvc.perform(post("/api/courses").with(user("anna")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Databases\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Databases"));

        courseService.create(new CourseRequest("Algorithms"), "anna");
        courseService.create(new CourseRequest("Private"), "piotr");

        mvc.perform(get("/api/courses").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Algorithms"))
                .andExpect(jsonPath("$[1].name").value("Databases"));
    }

    @Test
    void updatesCourse() throws Exception {
        Long id = courseService.create(new CourseRequest("Old name"), "anna").id();
        mvc.perform(put("/api/courses/" + id).with(user("anna")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New name\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New name"));
    }

    @Test
    void deletingCourseKeepsItsTasks() throws Exception {
        Long courseId = courseService.create(new CourseRequest("Math"), "anna").id();
        Long taskId = taskService.create(
                new TaskRequest("Homework", null, null, Priority.MEDIUM, TaskStatus.TODO, null, courseId),
                "anna").id();

        mvc.perform(delete("/api/courses/" + courseId).with(user("anna")).with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/tasks/" + taskId).with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Homework"))
                .andExpect(jsonPath("$.courseId").doesNotExist());
    }

    @Test
    void blankNameIsRejected() throws Exception {
        mvc.perform(post("/api/courses").with(user("anna")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").value("Name is required"));
    }

    @Test
    void otherUsersCannotEditDeleteOrUseCourse() throws Exception {
        Long courseId = courseService.create(new CourseRequest("Secret"), "anna").id();

        mvc.perform(put("/api/courses/" + courseId).with(user("piotr")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hacked\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/courses/" + courseId).with(user("piotr")).with(csrf()))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/tasks").with(user("piotr")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Test","priority":"LOW","status":"TODO","courseId":%d}
                                """.formatted(courseId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginIsRequired() throws Exception {
        mvc.perform(get("/api/courses")).andExpect(status().isUnauthorized());
    }
}
