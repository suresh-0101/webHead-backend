package com.dev.webhead.learning;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RemainingFeaturesTests {
    @Autowired
    private MockMvc mockMvc;
    private final Map<String, String> registeredEmails = new HashMap<>();

    @Test
    void membersCanOrganizeContentVoteAndComment() throws Exception {
        String owner = register("owner");
        String member = register("member");
        String communitySlug = createCommunity(owner, "Learning Space", "PUBLIC");
        mockMvc.perform(get("/api/communities/{slug}/activity", communitySlug)
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("COMMUNITY_CREATED"));
        String moduleId = mockMvc.perform(post("/api/communities/{slug}/modules", communitySlug)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Java Basics","description":"Core Java"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Java Basics"))
                .andReturn().getResponse().getContentAsString();
        moduleId = json(moduleId, "id");

        String resourceResponse = mockMvc.perform(post("/api/modules/{id}/resources", moduleId)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Java Collections Guide",
                                  "description":"Reference",
                                  "resourceType":"BLOG",
                                  "resourceUrl":"https://example.test/collections"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String resourceId = json(resourceResponse, "id");
        mockMvc.perform(post("/api/modules/{id}/resources", moduleId)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Video lesson",
                                  "description":"YouTube tutorial",
                                  "resourceType":"VIDEO",
                                  "resourceUrl":"https://youtube.com/watch?v=example"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("VIDEO"));
        mockMvc.perform(get("/api/modules/{id}/resource-categories", moduleId)
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("VIDEO"))
                .andExpect(jsonPath("$[0].count").value(1));
        mockMvc.perform(get("/api/modules/{id}/resources", moduleId)
                        .param("category", "VIDEO")
                        .param("sort", "popular")
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].resourceType").value("VIDEO"));
        mockMvc.perform(get("/api/modules/{id}/resources", moduleId)
                        .param("category", "BLOG")
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(post("/api/modules/{id}/resources", moduleId)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Invalid video",
                                  "description":"",
                                  "resourceType":"VIDEO",
                                  "resourceUrl":"https://example.test/video"
                                }
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/dashboard").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recentResources[0].title").value("Video lesson"));

        mockMvc.perform(post("/api/communities/{slug}/join", communitySlug)
                        .header("Authorization", bearer(member)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/resources/{id}/vote", resourceId)
                        .header("Authorization", bearer(member))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voteType\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(1));

        String commentResponse = mockMvc.perform(post("/api/resources/{id}/comments", resourceId)
                        .header("Authorization", bearer(member))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Helpful guide\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String commentId = json(commentResponse, "id");

        mockMvc.perform(post("/api/resources/{id}/comments", resourceId)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Thanks for sharing","parentCommentId":"%s"}
                                """.formatted(commentId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/resources/{id}/comments", resourceId)
                        .header("Authorization", bearer(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].replies[0].content").value("Thanks for sharing"));

        mockMvc.perform(delete("/api/resources/{id}/vote", resourceId)
                        .header("Authorization", bearer(member)))
                .andExpect(status().isNoContent());
    }

    @Test
    void privateJoinRequestsAndSingleUseInvitationsWork() throws Exception {
        String owner = register("privateowner");
        String requester = register("requester");
        String invitee = register("invitee");
        String secondInvitee = register("secondinvite");
        String slug = createCommunity(owner, "Private Circle", "PRIVATE");

        mockMvc.perform(post("/api/communities/{slug}/join-request", slug)
                        .header("Authorization", bearer(requester)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        String requestId = mockMvc.perform(get("/api/communities/{slug}/join-requests", slug)
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        requestId = jsonArray(requestId, 0, "id");

        mockMvc.perform(patch("/api/join-requests/{id}", requestId)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/communities/{slug}", slug)
                        .header("Authorization", bearer(requester)))
                .andExpect(status().isOk());

        String invitationResponse = mockMvc.perform(post("/api/communities/{slug}/invitations", slug)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteeEmail":"%s","expiresInDays":2,"maxUses":1}
                                """.formatted(registeredEmails.get("invitee"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String invitationId = json(invitationResponse, "id");

        mockMvc.perform(get("/api/users/me/notifications").header("Authorization", bearer(invitee)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("COMMUNITY_INVITATION"))
                .andExpect(jsonPath("$[0].referenceId").value(invitationId));

        mockMvc.perform(post("/api/invitations/{id}/accept-targeted", invitationId)
                        .header("Authorization", bearer(invitee)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MEMBER"));

        mockMvc.perform(post("/api/invitations/{id}/accept-targeted", invitationId)
                        .header("Authorization", bearer(secondInvitee)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/invitations/{id}/accept-targeted", invitationId)
                        .header("Authorization", bearer(invitee)))
                .andExpect(status().isGone());
    }

    @Test
    void profileAndNotificationsCanBeUpdatedAndRead() throws Exception {
        String user = register("profile");
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/users/me")
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"profile-updated",
                                  "email":"profile-updated@example.test",
                                  "fullName":"Profile Updated",
                                  "profileImage":"",
                                  "bio":"Learning together"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("profile-updated"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mockMvc.perform(get("/api/users/me/notifications/unread-count")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(content().string("0"));
        mockMvc.perform(patch("/api/users/me/notifications/read-all")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk());
    }

    @Test
    void pdfUploadAndResourceReportModerationWork() throws Exception {
        String owner = register("reportowner");
        String member = register("reportmember");
        String slug = createCommunity(owner, "Moderated Learning", "PUBLIC");
        String moduleId = json(mockMvc.perform(post("/api/communities/{slug}/modules", slug)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Study\",\"description\":\"\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "id");
        MockMultipartFile pdf = new MockMultipartFile("file", "guide.pdf", "application/pdf",
                "%PDF-1.7\nsample".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        String pdfResponse = mockMvc.perform(multipart("/api/modules/{id}/resources/pdf", moduleId)
                        .file(pdf)
                        .param("title", "PDF Guide")
                        .param("description", "A test PDF")
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String pdfId = json(pdfResponse, "id");
        mockMvc.perform(get("/api/resources/{id}/file", pdfId)
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        String resourceId = json(mockMvc.perform(post("/api/modules/{id}/resources", moduleId)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Broken resource",
                                  "description":"Needs moderator review",
                                  "resourceType":"BLOG",
                                  "resourceUrl":"https://example.test/broken"
                                }
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "id");

        mockMvc.perform(post("/api/communities/{slug}/join", slug).header("Authorization", bearer(member)))
                .andExpect(status().isOk());
        String reportId = json(mockMvc.perform(post("/api/resources/{id}/reports", resourceId)
                        .header("Authorization", bearer(member))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"BROKEN_LINK\",\"description\":\"The URL is unavailable\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "id");

        mockMvc.perform(patch("/api/reports/{id}", reportId)
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"HIDDEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));

        mockMvc.perform(get("/api/resources/{id}", resourceId).header("Authorization", bearer(member)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/resources/{id}", resourceId).header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));

        mockMvc.perform(delete("/api/resources/{id}", pdfId).header("Authorization", bearer(owner)))
                .andExpect(status().isNoContent());
    }

    private String register(String prefix) throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        String email = prefix + "-" + unique + "@example.test";
        registeredEmails.put(prefix, email);
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s-%s",
                                  "email": "%s",
                                  "password": "password123",
                                  "fullName": "Test User"
                                }
                                """.formatted(prefix, unique, email)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json(response, "accessToken");
    }

    private String createCommunity(String token, String name, String visibility) throws Exception {
        String response = mockMvc.perform(post("/api/communities")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "description": "Test community",
                                  "visibility": "%s"
                                }
                                """.formatted(name, visibility)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json(response, "slug");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String json(String body, String property) throws Exception {
        return tools.jackson.databind.json.JsonMapper.builder().build().readTree(body).get(property).asString();
    }

    private String jsonArray(String body, int index, String property) throws Exception {
        return tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(body).get(index).get(property).asString();
    }
}
