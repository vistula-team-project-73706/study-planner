package com.studyplanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.studyplanner.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthApiTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    @Test
    void registeredUserCanLogInAndOut() throws Exception {
        register("Anna", "test-pass-1").andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("anna"));

        MockHttpSession session = (MockHttpSession) login("anna", "test-pass-1")
                .andExpect(status().isNoContent())
                .andReturn().getRequest().getSession();

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("anna"));

        mvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void passwordIsStoredAsHash() throws Exception {
        register("anna", "test-pass-1");
        assertThat(users.findByUsername("anna").orElseThrow().getPasswordHash())
                .startsWith("$2").doesNotContain("test-pass-1");
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        register("anna", "test-pass-1");
        login("anna", "wrong-pass").andExpect(status().isUnauthorized());
    }

    @Test
    void usernameCanBeUsedOnlyOnce() throws Exception {
        register("anna", "test-pass-1").andExpect(status().isCreated());
        register("ANNA", "test-pass-2").andExpect(status().isConflict());
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        register("a", "short").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.username").exists())
                .andExpect(jsonPath("$.fields.password").exists());
    }

    @Test
    void passwordOver72BytesIsRejected() throws Exception {
        register("anna", "ż".repeat(40)).andExpect(status().isBadRequest());
    }

    private ResultActions register(String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/register").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrf())
                .param("username", username).param("password", password));
    }
}
