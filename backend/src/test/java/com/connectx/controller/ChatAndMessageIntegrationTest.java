package com.connectx.controller;

import com.connectx.dto.request.*;
import com.connectx.enums.ChatType;
import com.connectx.enums.MessageType;
import com.connectx.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatAndMessageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MessageReceiptRepository messageReceiptRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ChatParticipantRepository chatParticipantRepository;

    @Autowired
    private ChatRepository chatRepository;

    @Autowired
    private UserRepository userRepository;

    private String aliceToken;
    private Long aliceId;
    private String bobToken;
    private Long bobId;
    private String charlieToken;
    private Long charlieId;

    @BeforeEach
    void setUp() throws Exception {
        messageReceiptRepository.deleteAll();
        messageRepository.deleteAll();
        chatParticipantRepository.deleteAll();
        chatRepository.deleteAll();
        userRepository.deleteAll();

        JsonNode alice = registerUser("alice", "alice@connectx.dev");
        aliceToken = alice.get("token").asText();
        aliceId = alice.get("user").get("id").asLong();

        JsonNode bob = registerUser("bob", "bob@connectx.dev");
        bobToken = bob.get("token").asText();
        bobId = bob.get("user").get("id").asLong();

        JsonNode charlie = registerUser("charlie", "charlie@connectx.dev");
        charlieToken = charlie.get("token").asText();
        charlieId = charlie.get("user").get("id").asLong();
    }

    @Test
    void userSearchAndProfileUpdateWorkProperly() throws Exception {
        mockMvc.perform(get("/api/users/search?query=bo")
                .header("Authorization", "Bearer " + aliceToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].username").value("bob"));

        UpdateProfileRequest update = new UpdateProfileRequest();
        update.setBio("Senior Java Engineer");
        update.setUsername("alice_updated");

        mockMvc.perform(put("/api/users/profile")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("alice_updated"))
            .andExpect(jsonPath("$.bio").value("Senior Java Engineer"));
    }

    @Test
    void privateChatDeduplicationMessagesEditDeleteReadAndAuthorization() throws Exception {
        CreateChatRequest createReq = new CreateChatRequest();
        createReq.setChatType(ChatType.PRIVATE);
        createReq.setParticipantIds(List.of(bobId));

        MvcResult chatRes1 = mockMvc.perform(post("/api/chats")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.chatType").value("PRIVATE"))
            .andExpect(jsonPath("$.participants", hasSize(2)))
            .andReturn();

        long chatId = objectMapper.readTree(chatRes1.getResponse().getContentAsString()).get("id").asLong();

        // Creating same private chat again returns existing chat
        mockMvc.perform(post("/api/chats")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(chatId));

        // Charlie cannot access Alice-Bob private chat
        mockMvc.perform(get("/api/chats/" + chatId)
                .header("Authorization", "Bearer " + charlieToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/chats/" + chatId + "/messages")
                .header("Authorization", "Bearer " + charlieToken))
            .andExpect(status().isForbidden());

        // Alice sends a message
        SendMessageRequest msgReq = new SendMessageRequest();
        msgReq.setContent("Hello Bob!");
        msgReq.setMessageType(MessageType.TEXT);

        MvcResult msgRes = mockMvc.perform(post("/api/chats/" + chatId + "/messages")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(msgReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.content").value("Hello Bob!"))
            .andExpect(jsonPath("$.senderId").value(aliceId))
            .andReturn();

        long messageId = objectMapper.readTree(msgRes.getResponse().getContentAsString()).get("id").asLong();

        // Bob sees unread count = 1, then reads it
        mockMvc.perform(get("/api/chats")
                .header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].unreadCount").value(1));

        mockMvc.perform(post("/api/chats/" + chatId + "/read")
                .header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.readMessageIds", hasItem((int) messageId)));

        mockMvc.perform(get("/api/chats")
                .header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].unreadCount").value(0));

        // Bob cannot edit Alice's message
        UpdateMessageRequest editReq = new UpdateMessageRequest();
        editReq.setContent("Hacked!");
        mockMvc.perform(put("/api/messages/" + messageId)
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(editReq)))
            .andExpect(status().isForbidden());

        // Alice edits and then soft-deletes her message
        editReq.setContent("Hello Bob (edited)!");
        mockMvc.perform(put("/api/messages/" + messageId)
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(editReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").value("Hello Bob (edited)!"))
            .andExpect(jsonPath("$.updatedAt").isNotEmpty());

        mockMvc.perform(delete("/api/messages/" + messageId)
                .header("Authorization", "Bearer " + aliceToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.deleted").value(true))
            .andExpect(jsonPath("$.content").value("This message was deleted"));
    }

    @Test
    void groupChatCreationParticipantAdminAndFileUpload() throws Exception {
        CreateChatRequest groupReq = new CreateChatRequest();
        groupReq.setChatType(ChatType.GROUP);
        groupReq.setChatName("Engineering");
        groupReq.setParticipantIds(List.of(bobId));

        MvcResult groupRes = mockMvc.perform(post("/api/chats")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(groupReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.chatType").value("GROUP"))
            .andExpect(jsonPath("$.chatName").value("Engineering"))
            .andReturn();

        long groupId = objectMapper.readTree(groupRes.getResponse().getContentAsString()).get("id").asLong();

        AddParticipantsRequest addReq = new AddParticipantsRequest();
        addReq.setUserIds(List.of(charlieId));

        // Bob (MEMBER) cannot add participants
        mockMvc.perform(post("/api/chats/" + groupId + "/participants")
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(addReq)))
            .andExpect(status().isForbidden());

        // Alice (ADMIN) can add Charlie
        mockMvc.perform(post("/api/chats/" + groupId + "/participants")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(addReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.participants", hasSize(3)));

        // File upload (image + blocked executable)
        MockMultipartFile image = new MockMultipartFile(
            "file", "avatar.png", "image/png", "png-bytes".getBytes()
        );
        mockMvc.perform(multipart("/api/files/upload")
                .file(image)
                .header("Authorization", "Bearer " + aliceToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.messageType").value("IMAGE"))
            .andExpect(jsonPath("$.url", startsWith("/uploads/")));

        MockMultipartFile exe = new MockMultipartFile(
            "file", "malware.exe", "application/octet-stream", "bad".getBytes()
        );
        mockMvc.perform(multipart("/api/files/upload")
                .file(exe)
                .header("Authorization", "Bearer " + aliceToken))
            .andExpect(status().isBadRequest());
    }

    private JsonNode registerUser(String username, String email) throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername(username);
        req.setEmail(email);
        req.setPassword("password123");
        req.setConfirmPassword("password123");

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
