package com.careride.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminPartnerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanListPartners() throws Exception {
        mockMvc.perform(get("/api/admin/partners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreatePartnerAndRejectDuplicateEmail() throws Exception {
        String email = "partner-" + UUID.randomUUID() + "@example.com";
        String body = """
                {"email":"%s","password":"Partner@123"}
                """.formatted(email);

        mockMvc.perform(post("/api/admin/partners")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("PARTNER"));

        mockMvc.perform(post("/api/admin/partners")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "CARETAKER")
    void caretakerCannotCreatePartner() throws Exception {
        mockMvc.perform(post("/api/admin/partners")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"partner@example.com\",\"password\":\"Partner@123\"}"))
                .andExpect(status().isForbidden());
    }
}
