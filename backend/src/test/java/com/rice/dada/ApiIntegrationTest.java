package com.rice.dada;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    JsonNode call(MockHttpServletRequestBuilder req, MockHttpSession session, Object body, int status)
            throws Exception {
        if (session != null)
            req.session(session);
        if (body != null)
            req.contentType("application/json").content(json.writeValueAsString(body));
        var result = mvc.perform(req).andReturn();
        assertEquals(status, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        return json.readTree(result.getResponse().getContentAsString());
    }

    MockHttpSession login(String account, String password) throws Exception {
        var r = mvc
                .perform(post("/users/login").contentType("application/json")
                        .content(json.writeValueAsString(Map.of("userAccount", account, "userPassword", password))))
                .andReturn();
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertFalse(r.getResponse().getContentAsString().contains("userPassword"));
        return (MockHttpSession) r.getRequest().getSession(false);
    }

    Map<String, Object> app(String name, int type, int strategy) {
        return Map.of("appName", name, "appDesc", "desc", "appIcon", "", "appType", type, "scoringStrategy", strategy);
    }

    Map<String, Object> question(String appId, String attribute, Object a, Object b) {
        return Map.of("appId", appId, "questionContent", List.of(Map.of("title", "Pick", "options", List
                .of(Map.of("key", "A", "value", "A", attribute, a), Map.of("key", "B", "value", "B", attribute, b)))));
    }

    Map<String, Object> rule(String id, String name, int score, List<String> props) {
        return Map.of("appId", id, "resultName", name, "resultDesc", "snapshot", "resultPicture", "",
                "resultScoreRange", score, "resultProp", props);
    }

    @Test
    void completeWorkflowAndPermissions() throws Exception {
        var admin = login("testadmin", "Admin123456");
        var registration = Map.of("userAccount", "owner_one", "userPassword", "Password123", "checkPassword",
                "Password123", "userRole", "admin");
        var ownerId = call(post("/users/register"), null, registration, 200).at("/data/id").asText();
        call(post("/users/register"), null, registration, 409);
        call(post("/users/register"), null,
                Map.of("userAccount", "other_user", "userPassword", "Password123", "checkPassword", "Password123"),
                200);
        var owner = login("owner_one", "Password123");
        var other = login("other_user", "Password123");
        assertEquals("user", call(get("/users/me"), owner, null, 200).at("/data/userRole").asText());
        call(get("/users"), owner, null, 403);
        call(post("/apps"), null, app("No auth", 0, 0), 401);
        var appId = call(post("/apps"), owner, app("Quiz", 0, 0), 200).at("/data/id").asText();
        call(get("/apps/" + appId), null, null, 403);
        call(put("/apps/" + appId), other, app("Stolen", 0, 0), 403);
        call(get("/apps").param("manage", "true"), owner, null, 403);
        call(get("/apps").param("mine", "true"), null, null, 401);
        var qid = call(post("/questions"), owner, question(appId, "score", 2, 0), 200).at("/data/id").asText();
        call(post("/questions"), owner, question(appId, "score", 2, 0), 409);
        call(post("/scoring-results"), owner, rule(appId, "Low", 0, List.of()), 200);
        var ruleId = call(post("/scoring-results"), owner, rule(appId, "High", 2, List.of()), 200).at("/data/id")
                .asText();
        call(post("/scoring-results"), owner, rule(appId, "Duplicate", 2, List.of()), 409);
        call(post("/apps/" + appId + "/review"), owner, Map.of("reviewStatus", 1), 403);
        call(post("/apps/" + appId + "/review"), admin, Map.of("reviewStatus", 1, "reviewMessage", "ok"), 200);
        var publicQuestion = call(get("/questions/by-app/" + appId), null, null, 200);
        assertTrue(publicQuestion.at("/data/questionContent/0/options/0/score").isNull());
        call(get("/scoring-results/by-app/" + appId), other, null, 403);
        call(post("/answers"), other, Map.of("appId", appId, "choices", List.of("X")), 400);
        call(post("/answers"), other, Map.of("appId", appId, "choices", List.of("A", "B")), 400);
        var answer = call(post("/answers"), other, Map.of("appId", appId, "choices", List.of("A")), 200).path("data");
        assertEquals(2, answer.path("resultScore").asInt());
        assertEquals(0, answer.path("scoringStrategy").asInt(-1));
        assertEquals("High", answer.path("resultName").asText());
        var aid = answer.path("id").asText();
        call(get("/answers/" + aid), owner, null, 403);
        call(get("/answers").param("manage", "true"), owner, null, 403);
        assertEquals(0, call(get("/answers"), owner, null, 200).at("/data/total").asInt());
        call(delete("/answers/" + aid), other, null, 403);
        call(put("/scoring-results/" + ruleId), owner, rule(appId, "Changed", 2, List.of()), 200);
        assertEquals(0, call(get("/apps/" + appId), owner, null, 200).at("/data/reviewStatus").asInt());
        assertEquals("High", call(get("/answers/" + aid), other, null, 200).at("/data/resultName").asText());
        call(post("/answers"), other, Map.of("appId", appId, "choices", List.of("A")), 403);
        call(put("/questions/" + qid), owner, question(appId, "score", 3, 0), 200);
        call(put("/apps/" + appId), owner, app("Changed type", 1, 0), 409);
        call(delete("/questions/" + qid), owner, null, 200);
        var qid2 = call(post("/questions"), owner, question(appId, "score", 1, 0), 200).at("/data/id").asText();
        assertNotEquals(qid, qid2);
        call(delete("/apps/" + appId), owner, null, 200);
        call(get("/apps/" + appId), owner, null, 404);
        assertEquals("High", call(get("/answers/" + aid), other, null, 200).at("/data/resultName").asText());
        call(delete("/answers/" + aid), admin, null, 200);
        // Banning an account invalidates an existing session on its next request.
        call(put("/users/" + ownerId), admin, Map.of("userName", "Banned", "userRole", "ban"), 200);
        call(get("/users/me"), owner, null, 401);
    }

    @Test
    void assessmentAiValidationAndAdminGuard() throws Exception {
        var admin = login("testadmin", "Admin123456");
        var adminId = call(get("/users/me"), admin, null, 200).at("/data/id").asText();
        call(put("/users/" + adminId), admin, Map.of("userName", "admin", "userRole", "user"), 409);
        call(delete("/users/" + adminId), admin, null, 400);
        var uid = call(post("/users"), admin, Map.of("userAccount", "managed_user", "userPassword", "Password123",
                "userName", "Managed", "userRole", "user"), 200).at("/data/id").asText();
        call(delete("/users/" + uid), admin, null, 200);
        var id = call(post("/apps"), admin, app("Assessment", 1, 0), 200).at("/data/id").asText();
        call(post("/questions"), admin, question(id, "score", 1, 0), 400);
        call(post("/questions"), admin, question(id, "prop", "I", "E"), 200);
        call(post("/scoring-results"), admin, rule(id, "Introvert", 0, List.of("I")), 200);
        call(post("/scoring-results"), admin, rule(id, "Extrovert", 0, List.of("E")), 200);
        call(post("/apps/" + id + "/review"), admin, Map.of("reviewStatus", 1), 200);
        var answer = call(post("/answers"), admin, Map.of("appId", id, "choices", List.of("B")), 200);
        assertEquals("Extrovert", answer.at("/data/resultName").asText());
        assertTrue(answer.at("/data/resultScore").isNull());
        assertEquals(0, answer.at("/data/scoringStrategy").asInt(-1));
        call(put("/apps/" + id), admin, app("Assessment AI", 1, 1), 200);
        call(post("/apps/" + id + "/review"), admin, Map.of("reviewStatus", 1), 200);
        call(post("/answers"), admin, Map.of("appId", id, "choices", List.of("A")), 501);
        call(post("/questions/ai/generate"), admin, null, 501);
        call(get("/apps").param("pageSize", "101"), null, null, 400);
        call(get("/apps").param("current", "0"), null, null, 400);
        call(post("/users/register"), null,
                Map.of("userAccount", "wide_pwd", "userPassword", "密".repeat(30), "checkPassword", "密".repeat(30)),
                400);
        call(post("/apps"), admin, app("", 0, 0), 400);
        call(post("/apps").header("Origin", "https://evil.example"), admin, app("CSRF", 0, 0), 403);
        call(post("/users/login"), null, Map.of("userAccount", "testadmin", "userPassword", "wrong"), 400);
        var docs = call(get("/v3/api-docs"), null, null, 200);
        assertTrue(docs.path("paths").has("/answers"));
        call(get("/health"), null, null, 200);
    }
}
