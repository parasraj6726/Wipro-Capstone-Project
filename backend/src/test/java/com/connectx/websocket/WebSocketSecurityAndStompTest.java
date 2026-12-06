package com.connectx.websocket;

import com.connectx.entity.User;
import com.connectx.enums.UserStatus;
import com.connectx.repository.ChatParticipantRepository;
import com.connectx.security.CustomUserDetailsService;
import com.connectx.security.JwtService;
import com.connectx.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebSocketSecurityAndStompTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private ChatParticipantRepository chatParticipantRepository;

    @Mock
    private MessageChannel messageChannel;

    private WebSocketAuthChannelInterceptor interceptor;
    private UserPrincipal alicePrincipal;

    @BeforeEach
    void setUp() {
        interceptor = new WebSocketAuthChannelInterceptor(
            jwtService,
            userDetailsService,
            chatParticipantRepository
        );
        User alice = new User();
        alice.setId(10L);
        alice.setUsername("alice");
        alice.setEmail("alice@connectx.dev");
        alice.setPassword("hashed");
        alice.setStatus(UserStatus.ONLINE);
        alicePrincipal = new UserPrincipal(alice);
    }

    @Test
    void connectWithValidJwtSetsPrincipal() {
        when(jwtService.extractEmail("valid.jwt")).thenReturn("alice@connectx.dev");
        when(userDetailsService.loadUserByUsername("alice@connectx.dev")).thenReturn(alicePrincipal);
        when(jwtService.isTokenValid("valid.jwt", alicePrincipal)).thenReturn(true);

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer valid.jwt");
        accessor.setLeaveMutable(true);
        Message<byte[]> msg = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(msg, messageChannel);
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
        assertNotNull(resultAccessor.getUser());
        assertEquals("alice@connectx.dev", resultAccessor.getUser().getName());
    }

    @Test
    void connectWithoutAuthorizationHeaderThrowsAccessDenied() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        Message<byte[]> msg = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(msg, messageChannel));
    }

    @Test
    void subscribeToAuthorizedChatSucceedsAndUnauthorizedChatThrows() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
            alicePrincipal, null, alicePrincipal.getAuthorities()
        );

        when(chatParticipantRepository.existsByChatIdAndUserId(42L, 10L)).thenReturn(true);
        when(chatParticipantRepository.existsByChatIdAndUserId(99L, 10L)).thenReturn(false);

        StompHeaderAccessor allowedAccessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        allowedAccessor.setUser(auth);
        allowedAccessor.setDestination("/topic/chat/42");
        Message<byte[]> allowedMsg = MessageBuilder.createMessage(new byte[0], allowedAccessor.getMessageHeaders());
        assertDoesNotThrow(() -> interceptor.preSend(allowedMsg, messageChannel));

        StompHeaderAccessor deniedAccessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        deniedAccessor.setUser(auth);
        deniedAccessor.setDestination("/topic/chat/99");
        Message<byte[]> deniedMsg = MessageBuilder.createMessage(new byte[0], deniedAccessor.getMessageHeaders());
        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(deniedMsg, messageChannel));
    }
}
