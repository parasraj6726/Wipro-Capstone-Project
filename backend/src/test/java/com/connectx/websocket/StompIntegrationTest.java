package com.connectx.websocket;

import com.connectx.dto.request.CreateChatRequest;
import com.connectx.dto.request.RegisterRequest;
import com.connectx.dto.response.AuthResponse;
import com.connectx.dto.response.ChatResponse;
import com.connectx.dto.response.MessageResponse;
import com.connectx.dto.websocket.WsChatMessageRequest;
import com.connectx.enums.ChatType;
import com.connectx.enums.MessageType;
import com.connectx.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class StompIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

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

    @BeforeEach
    void cleanUp() {
        messageReceiptRepository.deleteAll();
        messageRepository.deleteAll();
        chatParticipantRepository.deleteAll();
        chatRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void stompSendPersistsAndBroadcastsRealTimeMessage() throws Exception {
        AuthResponse alice = register("ws_alice", "ws_alice@connectx.dev");
        AuthResponse bob = register("ws_bob", "ws_bob@connectx.dev");

        CreateChatRequest chatReq = new CreateChatRequest();
        chatReq.setChatType(ChatType.PRIVATE);
        chatReq.setParticipantIds(List.of(bob.getUser().getId()));

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(alice.getToken());
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<ChatResponse> chatRes = restTemplate.exchange(
            "/api/chats",
            HttpMethod.POST,
            new HttpEntity<>(chatReq, headers),
            ChatResponse.class
        );
        assertEquals(HttpStatus.CREATED, chatRes.getStatusCode());
        long chatId = chatRes.getBody().getId();

        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        stompClient.setMessageConverter(converter);

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + bob.getToken());

        String wsUrl = "ws://localhost:" + port + "/ws-native";
        StompSession bobSession = stompClient
            .connectAsync(wsUrl, new WebSocketHttpHeaders(), connectHeaders, new StompSessionHandlerAdapter() {})
            .get(5, TimeUnit.SECONDS);

        CompletableFuture<MessageResponse> receivedFuture = new CompletableFuture<>();
        bobSession.subscribe("/topic/chat/" + chatId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return MessageResponse.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                receivedFuture.complete((MessageResponse) payload);
            }
        });

        StompHeaders aliceConnect = new StompHeaders();
        aliceConnect.add("Authorization", "Bearer " + alice.getToken());
        StompSession aliceSession = stompClient
            .connectAsync(wsUrl, new WebSocketHttpHeaders(), aliceConnect, new StompSessionHandlerAdapter() {})
            .get(5, TimeUnit.SECONDS);

        Thread.sleep(200);

        WsChatMessageRequest wsMsg = new WsChatMessageRequest();
        wsMsg.setChatId(chatId);
        wsMsg.setContent("Hello over WebSocket!");
        wsMsg.setMessageType(MessageType.TEXT);
        aliceSession.send("/app/chat.send", wsMsg);

        MessageResponse received = receivedFuture.get(5, TimeUnit.SECONDS);
        assertNotNull(received.getId());
        assertEquals("Hello over WebSocket!", received.getContent());
        assertEquals("ws_alice", received.getSenderUsername());
        assertEquals(1, messageRepository.count());

        aliceSession.disconnect();
        bobSession.disconnect();
        stompClient.stop();
    }

    private AuthResponse register(String username, String email) {
        RegisterRequest req = new RegisterRequest();
        req.setUsername(username);
        req.setEmail(email);
        req.setPassword("password123");
        req.setConfirmPassword("password123");
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity("/api/auth/register", req, AuthResponse.class);
        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        return res.getBody();
    }
}
