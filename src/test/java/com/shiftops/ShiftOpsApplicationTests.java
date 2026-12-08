package com.shiftops;

import com.shiftops.initializer.DataInitializer;
import com.shiftops.repository.CheckpointRepository;
import com.shiftops.repository.IncidentRepository;
import com.shiftops.repository.PatrolLogRepository;
import com.shiftops.repository.ShiftRepository;
import com.shiftops.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ShiftOpsApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataInitializer dataInitializer;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShiftRepository shiftRepository;

    @Autowired
    private CheckpointRepository checkpointRepository;

    @Autowired
    private PatrolLogRepository patrolLogRepository;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loadsSeedDataAndDoesNotDuplicateItWhenRunAgain() {
        assertSeedDataCounts();
        assertThat(passwordEncoder.matches(
                "Admin@123", userRepository.findByUsername("admin").orElseThrow().getPasswordHash())).isTrue();

        dataInitializer.run(new DefaultApplicationArguments());

        assertSeedDataCounts();
    }

    @Test
    void browserEntryIsPublicButApiRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/shifts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fieldStaffCanReadWithJwtButCannotCreateShifts() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"fieldstaff","password":"Field@123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(get("/api/shifts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/shifts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Test","location":"HQ","startAt":"2026-11-30T09:00:00","endAt":"2026-11-30T17:00:00"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginRejectsIncorrectPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    private void assertSeedDataCounts() {
        assertThat(userRepository.count()).isEqualTo(4);
        assertThat(shiftRepository.count()).isEqualTo(3);
        assertThat(checkpointRepository.count()).isEqualTo(3);
        assertThat(patrolLogRepository.count()).isEqualTo(2);
        assertThat(incidentRepository.count()).isEqualTo(2);
    }
}
