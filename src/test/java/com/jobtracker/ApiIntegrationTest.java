package com.jobtracker;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end tests: real Spring context, real security filters, in-memory H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // ---------- helpers ----------

    private String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private String registerAndGetToken(String email) throws Exception {
        String body = """
                {"name":"Test User","email":"%s","password":"password123"}
                """.formatted(email);
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private String applicationJson(String company, String position, String status) {
        return """
                {"company":"%s","position":"%s","status":"%s","location":"Pune","appliedDate":"2026-12-01"}
                """.formatted(company, position, status);
    }

    private int createApplication(String token, String company, String position, String status) throws Exception {
        String response = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationJson(company, position, status)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    // ---------- authentication ----------

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void garbageTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/applications").header("Authorization", "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerThenLoginWorks() throws Exception {
        String email = uniqueEmail();
        registerAndGetToken(email);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        String email = uniqueEmail();
        registerAndGetToken(email);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        String email = uniqueEmail();
        registerAndGetToken(email);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Again\",\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void registerValidationReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    // ---------- applications ----------

    @Test
    void createListUpdateAndDeleteAnApplication() throws Exception {
        String token = registerAndGetToken(uniqueEmail());
        int id = createApplication(token, "Infosys", "Java Developer", "APPLIED");

        mockMvc.perform(get("/api/applications").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].company").value("Infosys"));

        mockMvc.perform(put("/api/applications/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationJson("Infosys", "Java Developer", "INTERVIEW")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERVIEW"));

        mockMvc.perform(delete("/api/applications/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/applications/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidApplicationReturns400() throws Exception {
        String token = registerAndGetToken(uniqueEmail());

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"\",\"position\":\"Dev\",\"status\":\"APPLIED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.company").exists());
    }

    @Test
    void unknownStatusValueReturns400() throws Exception {
        String token = registerAndGetToken(uniqueEmail());

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationJson("TCS", "Dev", "MAYBE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void userCannotSeeOrChangeAnotherUsersApplication() throws Exception {
        String ownerToken = registerAndGetToken(uniqueEmail());
        String otherToken = registerAndGetToken(uniqueEmail());
        int id = createApplication(ownerToken, "Wipro", "Backend Developer", "APPLIED");

        mockMvc.perform(get("/api/applications/" + id).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/applications/" + id).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/applications").header("Authorization", "Bearer " + otherToken))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void searchFilterAndPagingWork() throws Exception {
        String token = registerAndGetToken(uniqueEmail());
        createApplication(token, "Zebra Tech", "Java Developer", "APPLIED");
        createApplication(token, "Zebra Systems", "QA Engineer", "INTERVIEW");
        createApplication(token, "Other Corp", "Java Developer", "OFFER");

        mockMvc.perform(get("/api/applications").param("q", "zebra")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/applications").param("status", "OFFER")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].company").value("Other Corp"));

        mockMvc.perform(get("/api/applications").param("size", "2").param("page", "1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void statsCountApplicationsPerStatus() throws Exception {
        String token = registerAndGetToken(uniqueEmail());
        createApplication(token, "A", "Dev", "APPLIED");
        createApplication(token, "B", "Dev", "APPLIED");
        createApplication(token, "C", "Dev", "REJECTED");

        mockMvc.perform(get("/api/applications/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.byStatus.APPLIED").value(2))
                .andExpect(jsonPath("$.byStatus.REJECTED").value(1))
                .andExpect(jsonPath("$.byStatus.OFFER").value(0));
    }
}
