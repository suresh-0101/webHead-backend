package com.dev.webhead.community;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CommunityOwnerActionsTests {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void ownerCanEditCommunityAndSlugTracksUpdatedName() throws Exception {
        String ownerToken = register("owner");
        String slug = createCommunity(ownerToken, "Old Name");

        mockMvc.perform(put("/api/communities/{slug}", slug)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "New Name",
                                  "description": "Updated description",
                                  "imageUrl": "",
                                  "visibility": "PRIVATE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("new-name"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.myRole").value("OWNER"));
    }

    @Test
    void nonOwnerCannotEditOrDeleteCommunity() throws Exception {
        String ownerToken = register("owner");
        String memberToken = register("member");
        String slug = createCommunity(ownerToken, "Shared Space");
        mockMvc.perform(post("/api/communities/{slug}/join", slug)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/communities/{slug}", slug)
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Hijacked Name",
                                  "description": "No",
                                  "imageUrl": "",
                                  "visibility": "PUBLIC"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/communities/{slug}", slug)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerCanDeleteCommunityAndItsMemberships() throws Exception {
        String ownerToken = register("deleteowner");
        String memberToken = register("deletemember");
        String slug = createCommunity(ownerToken, "To Delete");
        mockMvc.perform(post("/api/communities/{slug}/join", slug)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/communities/{slug}", slug)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/communities/{slug}", slug)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/communities/me")
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    private String register(String prefix) throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s-%s",
                                  "email": "%s-%s@example.test",
                                  "password": "password123",
                                  "fullName": "Test User"
                                }
                                """.formatted(prefix, unique, prefix, unique)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(response).get("accessToken").asString();
    }

    private String createCommunity(String token, String name) throws Exception {
        String response = mockMvc.perform(post("/api/communities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "description": "Test description",
                                  "imageUrl": "",
                                  "visibility": "PUBLIC"
                                }
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(response).get("slug").asString();
    }
}
