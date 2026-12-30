package com.studyplanner;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.studyplanner.task.*;
import com.studyplanner.user.User;
import com.studyplanner.user.UserRepository;
import java.time.LocalDate;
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
@Transactional // every test is rolled back, so tests do not affect each other
class TaskApiTest {

    private static final String VALID_TASK = """
            {"title":"Read chapter 3","description":"Pages 40-60","dueDate":"2027-01-10",
             "priority":"HIGH","status":"TODO"}""";

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired TaskService taskService;

    @BeforeEach
    void createUsers() {
        users.save(new User("anna", "not-used"));
        users.save(new User("piotr", "not-used"));
    }

    @Test
    void createsTask() throws Exception {
        mvc.perform(post("/api/tasks").with(user("anna")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_TASK))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Read chapter 3"))
                .andExpect(jsonPath("$.dueDate").value("2027-01-10"));
    }

    @Test
    void listsOnlyOwnTasksWithNearestDeadlineFirst() throws Exception {
        createTask("anna", "No deadline", null);
        createTask("anna", "Later", LocalDate.of(2027, 2, 1));
        createTask("anna", "Sooner", LocalDate.of(2027, 1, 5));
        createTask("piotr", "Private", null);

        mvc.perform(get("/api/tasks").with(user("anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].title").value("Sooner"))
                .andExpect(jsonPath("$[1].title").value("Later"))
                .andExpect(jsonPath("$[2].title").value("No deadline"));
    }

    @Test
    void updatesTask() throws Exception {
        Long id = createTask("anna", "Old title", null);
        mvc.perform(put("/api/tasks/" + id).with(user("anna")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TASK.replace("TODO", "DONE")))
                .andExpect(status().isOk());

        mvc.perform(get("/api/tasks/" + id).with(user("anna")))
                .andExpect(jsonPath("$.title").value("Read chapter 3"))
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void deletesTask() throws Exception {
        Long id = createTask("anna", "Delete me", null);
        mvc.perform(delete("/api/tasks/" + id).with(user("anna")).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/tasks/" + id).with(user("anna")))
                .andExpect(status().isNotFound());
    }

    @Test
    void otherUsersCannotReadChangeOrDeleteTask() throws Exception {
        Long id = createTask("anna", "Private", null);
        mvc.perform(get("/api/tasks/" + id).with(user("piotr"))).andExpect(status().isNotFound());
        mvc.perform(put("/api/tasks/" + id).with(user("piotr")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_TASK))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/tasks/" + id).with(user("piotr")).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void blankTitleIsRejected() throws Exception {
        mvc.perform(post("/api/tasks").with(user("anna")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TASK.replace("Read chapter 3", "  ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").value("Title is required"));
    }

    @Test
    void savesEstimatedHours() throws Exception {
        mvc.perform(post("/api/tasks").with(user("anna")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(taskWithHours(3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estimatedHours").value(3));
    }

    @Test
    void estimatedHoursOutsideRangeAreRejected() throws Exception {
        for (int hours : new int[] {0, 101}) {
            mvc.perform(post("/api/tasks").with(user("anna")).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(taskWithHours(hours)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fields.estimatedHours").exists());
        }
    }

    @Test
    void unknownPriorityIsRejected() throws Exception {
        mvc.perform(post("/api/tasks").with(user("anna")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TASK.replace("HIGH", "URGENT")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void loginIsRequired() throws Exception {
        mvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/api/tasks").with(user("anna"))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_TASK))
                .andExpect(status().isForbidden());
    }

    private String taskWithHours(int hours) {
        return VALID_TASK.replace("}", ",\"estimatedHours\":" + hours + "}");
    }

    private Long createTask(String username, String title, LocalDate dueDate) {
        return taskService.create(
                new TaskRequest(title, null, dueDate, Priority.MEDIUM, TaskStatus.TODO, null, null), username).id();
    }
}
