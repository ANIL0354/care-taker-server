package com.careride.booking;

import com.careride.user.entity.Role;
import com.careride.user.entity.User;
import com.careride.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PartnerBookingIntegrationTest {

    private static final String PARTNER_EMAIL = "partner-integration@example.com";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;

    @Test
    @WithMockUser(username = PARTNER_EMAIL, roles = "PARTNER")
    void partnerCanListAssignedBookings() throws Exception {
        ensurePartnerExists();

        mockMvc.perform(get("/api/partner/bookings/assigned"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(roles = "CARETAKER")
    void caretakerCannotListPartnerBookings() throws Exception {
        mockMvc.perform(get("/api/partner/bookings/assigned"))
                .andExpect(status().isForbidden());
    }

    private void ensurePartnerExists() {
        if (userRepository.findByEmail(PARTNER_EMAIL).isEmpty()) {
            userRepository.save(User.builder()
                    .name("Partner Integration")
                    .email(PARTNER_EMAIL)
                    .phone("")
                    .password("unused")
                    .role(Role.PARTNER)
                    .build());
        }
    }
}
