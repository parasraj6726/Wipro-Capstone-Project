package com.connectx.service;

import com.connectx.dto.request.CreateChatRequest;
import com.connectx.dto.request.SendMessageRequest;
import com.connectx.dto.response.ChatResponse;
import com.connectx.dto.response.MessageResponse;
import com.connectx.entity.*;
import com.connectx.enums.ChatType;
import com.connectx.enums.MessageType;
import com.connectx.enums.ReceiptStatus;
import com.connectx.enums.UserStatus;
import com.connectx.exception.BadRequestException;
import com.connectx.exception.UnauthorizedAccessException;
import com.connectx.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatAndMessageServiceTest {

    @Mock
    private ChatRepository chatRepository;
    @Mock
    private ChatParticipantRepository chatParticipantRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private MessageReceiptRepository messageReceiptRepository;

    private ChatService chatService;
    private MessageService messageService;

    private User alice;
    private User bob;
    private Chat chat;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(
            chatRepository,
            chatParticipantRepository,
            userRepository,
            messageRepository,
            messageReceiptRepository
        );
        messageService = new MessageService(
            messageRepository,
            messageReceiptRepository,
            chatRepository,
            chatParticipantRepository,
            userRepository,
            chatService
        );

        alice = new User();
        alice.setId(1L);
        alice.setUsername("alice");
        alice.setEmail("alice@connectx.dev");
        alice.setStatus(UserStatus.ONLINE);

        bob = new User();
        bob.setId(2L);
        bob.setUsername("bob");
        bob.setEmail("bob@connectx.dev");
        bob.setStatus(UserStatus.OFFLINE);

        chat = new Chat();
        chat.setId(10L);
        chat.setChatType(ChatType.PRIVATE);
    }

    @Test
    void createPrivateChatReusesExistingConversation() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(chatRepository.findPrivateChatBetweenUsers(1L, 2L)).thenReturn(Optional.of(chat));

        ChatParticipant cp1 = new ChatParticipant();
        cp1.setChat(chat);
        cp1.setUser(alice);
        ChatParticipant cp2 = new ChatParticipant();
        cp2.setChat(chat);
        cp2.setUser(bob);

        when(chatParticipantRepository.findByChatIdWithUser(10L)).thenReturn(List.of(cp1, cp2));
        when(messageRepository.findLatestMessageByChatId(10L)).thenReturn(Optional.empty());
        when(messageReceiptRepository.countUnreadByChatIdAndUserId(10L, 1L)).thenReturn(0L);

        CreateChatRequest req = new CreateChatRequest();
        req.setChatType(ChatType.PRIVATE);
        req.setParticipantIds(List.of(2L));

        ChatResponse response = chatService.createChat(1L, req);
        assertEquals(10L, response.getId());
        verify(chatRepository, never()).save(any());
    }

    @Test
    void sendMessagePersistsMessageAndInitializesReceipts() {
        ChatParticipant cp1 = new ChatParticipant();
        cp1.setChat(chat);
        cp1.setUser(alice);
        ChatParticipant cp2 = new ChatParticipant();
        cp2.setChat(chat);
        cp2.setUser(bob);

        when(chatRepository.findById(10L)).thenReturn(Optional.of(chat));
        when(chatParticipantRepository.existsByChatIdAndUserId(10L, 1L)).thenReturn(true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            m.setId(99L);
            return m;
        });
        when(chatParticipantRepository.findByChatIdWithUser(10L)).thenReturn(List.of(cp1, cp2));
        when(messageReceiptRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        SendMessageRequest req = new SendMessageRequest();
        req.setContent("Persisted message");
        req.setMessageType(MessageType.TEXT);

        MessageResponse res = messageService.sendMessage(10L, 1L, req);
        assertEquals(99L, res.getId());
        assertEquals("Persisted message", res.getContent());
        assertEquals(ReceiptStatus.SENT, res.getOverallStatus());
    }

    @Test
    void assertParticipantRejectsNonMemberAndEmptyMessageRejected() {
        when(chatParticipantRepository.existsByChatIdAndUserId(10L, 99L)).thenReturn(false);
        assertThrows(UnauthorizedAccessException.class, () -> chatService.assertParticipant(10L, 99L));

        when(chatRepository.findById(10L)).thenReturn(Optional.of(chat));
        when(chatParticipantRepository.existsByChatIdAndUserId(10L, 1L)).thenReturn(true);
        SendMessageRequest emptyReq = new SendMessageRequest();
        emptyReq.setContent("   ");
        assertThrows(BadRequestException.class, () -> messageService.sendMessage(10L, 1L, emptyReq));
    }
}
