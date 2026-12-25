
package com.growfin.taskmanager;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.beans.factory.annotation.Value;
import com.growfin.taskmanager.security.JwtService;
import com.growfin.taskmanager.repository.EmailJobRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EmailJobRepository emailJobs;

    @Value("${app.security.jwt-secret}")
    private String jwtSecret;

    @Value("${app.security.jwt-issuer}")
    private String jwtIssuer;

    private Integer userId;
    private String testEmail;
    private String token;

    @BeforeEach
    void createTestUser() throws Exception {

        // Generate a unique email for every test execution
        testEmail = "integration-" + UUID.randomUUID() + "@example.com";

        String userJson = """
                {
                    "name": "Integration User",
                    "email": "%s",
                    "password": "integration-password-123"
                }
                """.formatted(testEmail);

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode userNode = objectMapper.readTree(response);

        userId = userNode.get("userId").asInt();
        token = userNode.get("accessToken").asText();
    }

    @Test
    void shouldCreateRetrieveUpdateAndDeleteTask() throws Exception {

        // 1. Create task
        String taskJson = """
                {
                    "title": "Integration Test Task",
                    "description": "Test complete API flow",
                    "status": "TODO",
                    "userId": %d
                }
                """.formatted(userId);

        String createResponse = mockMvc.perform(authenticated(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskJson)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Integration Test Task"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Integer taskId = objectMapper.readTree(createResponse)
                .get("id").asInt();

        // 2. Retrieve task
        mockMvc.perform(get("/api/tasks/{id}", taskId))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(authenticated(get("/api/tasks/{id}", taskId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId));

        // 3. Search tasks by user
        mockMvc.perform(authenticated(get("/api/tasks")
                        .param("userId", userId.toString()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(taskId));

        // 4. Update task status
        String statusJson = """
                {
                    "status": "DONE"
                }
                """;

        mockMvc.perform(authenticated(patch("/api/tasks/{id}/status", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusJson)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));

        // 5. Delete task
        mockMvc.perform(authenticated(delete("/api/tasks/{id}", taskId)))
                .andExpect(status().isNoContent());

        // 6. Confirm task no longer exists
        mockMvc.perform(authenticated(get("/api/tasks/{id}", taskId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreateAndRetrieveUser() throws Exception {

        mockMvc.perform(authenticated(get("/api/users/{id}", userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.email").value(testEmail));
    }

    @Test
    void expiredAndWrongIssuerTokensReturnUnauthorized() throws Exception {
        String expired = new JwtService(objectMapper, jwtSecret, jwtIssuer, 0).issue(userId, false);
        String wrongIssuer = new JwtService(objectMapper, jwtSecret, "wrong-issuer", 900)
                .issue(userId, false);
        mockMvc.perform(get("/api/tasks/1").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tasks/1").header("Authorization", "Bearer " + wrongIssuer))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotReadAnotherUsersTaskEvenWhenBodyContainsThatUserId() throws Exception {
        String createBody = """
                {"title":"Private task","description":"A","status":"TODO","userId":%d}
                """.formatted(userId);
        String created = mockMvc.perform(authenticated(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON).content(createBody)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Integer taskId = objectMapper.readTree(created).get("id").asInt();

        String secondUserBody = """
                {"name":"Second User","email":"second-%s@example.com","password":"second-user-password-123"}
                """.formatted(UUID.randomUUID());
        String secondUser = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(secondUserBody))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String secondToken = objectMapper.readTree(secondUser).get("accessToken").asText();
        mockMvc.perform(get("/api/tasks/{id}", taskId)
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void repeatedTaskCreateReturnsOriginalTaskAndConflictingPayloadReturns422() throws Exception {
        String body = """
                {"title":"Idempotent","description":"Same body","status":"TODO","userId":%d}
                """.formatted(userId);
        String key = UUID.randomUUID().toString();
        String first = mockMvc.perform(authenticated(post("/api/tasks")
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Integer firstId = objectMapper.readTree(first).get("id").asInt();
        String repeated = mockMvc.perform(authenticated(post("/api/tasks")
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertEquals(firstId, objectMapper.readTree(repeated).get("id").asInt());
        assertEquals(1, emailJobs.findByTaskId(firstId).size());
        mockMvc.perform(authenticated(post("/api/tasks")
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("Idempotent", "Different"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void simultaneousSameKeyRequestsCommitOneTaskAndOneEmailJob() throws Exception {
        String body = """
                {"title":"Parallel idempotency","description":"one side effect","status":"TODO","userId":%d}
                """.formatted(userId);
        String key = UUID.randomUUID().toString();
        var pool = Executors.newFixedThreadPool(2);
        try {
            var request = post("/api/tasks").header("Authorization", "Bearer " + token)
                    .header("Idempotency-Key", key)
                    .contentType(MediaType.APPLICATION_JSON).content(body);
            var first = pool.submit(() -> mockMvc.perform(request).andReturn());
            var second = pool.submit(() -> mockMvc.perform(post("/api/tasks")
                    .header("Authorization", "Bearer " + token)
                    .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                    .content(body)).andReturn());
            var firstResult = first.get(10, TimeUnit.SECONDS).getResponse();
            var secondResult = second.get(10, TimeUnit.SECONDS).getResponse();
            assertEquals(201, firstResult.getStatus());
            assertEquals(201, secondResult.getStatus());
            Integer id1 = objectMapper.readTree(firstResult.getContentAsString()).get("id").asInt();
            Integer id2 = objectMapper.readTree(secondResult.getContentAsString()).get("id").asInt();
            assertEquals(id1, id2);
            assertEquals(1, emailJobs.findByTaskId(id1).size());
        } finally {
            pool.shutdownNow();
        }
    }

    private MockHttpServletRequestBuilder authenticated(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", UUID.randomUUID().toString());
    }

    @Test
    void shouldRejectInvalidUserRequest() throws Exception {

        String invalidJson = """
                {
                    "name": "",
                    "email": "not-an-email"
                }
                """;

        mockMvc.perform(authenticated(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson)))
                .andExpect(status().isBadRequest());
    }
}
