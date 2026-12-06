package com.connectx.websocket;

import com.connectx.repository.ChatParticipantRepository;
import com.connectx.security.CustomUserDetailsService;
import com.connectx.security.JwtService;
import com.connectx.security.UserPrincipal;
import io.jsonwebtoken.JwtException;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Pattern CHAT_TOPIC_PATTERN = Pattern.compile("^/topic/chat/(\\d+)(?:/(typing|receipts))?$");

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final ChatParticipantRepository chatParticipantRepository;

    public WebSocketAuthChannelInterceptor(
        JwtService jwtService,
        CustomUserDetailsService userDetailsService,
        ChatParticipantRepository chatParticipantRepository
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.chatParticipantRepository = chatParticipantRepository;
    }

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnection(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscription(accessor);
        } else if (StompCommand.SEND.equals(accessor.getCommand())) {
            requirePrincipal(accessor.getUser());
        }

        return message;
    }

    private void authenticateConnection(StompHeaderAccessor accessor) {
        String authHeader = extractAuthorizationHeader(accessor);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new AccessDeniedException("Missing or invalid Authorization header for WebSocket connection");
        }

        String token = authHeader.substring(7).trim();
        try {
            String email = jwtService.extractEmail(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            if (!jwtService.isTokenValid(token, userDetails)) {
                throw new AccessDeniedException("Invalid JWT token");
            }
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
            );
            accessor.setUser(authentication);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new AccessDeniedException("Invalid or expired JWT token");
        }
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        UserPrincipal principal = requirePrincipal(accessor.getUser());
        String destination = accessor.getDestination();
        if (destination == null) {
            throw new AccessDeniedException("Subscription destination is required");
        }

        Matcher matcher = CHAT_TOPIC_PATTERN.matcher(destination);
        if (matcher.matches()) {
            long chatId = Long.parseLong(matcher.group(1));
            if (!chatParticipantRepository.existsByChatIdAndUserId(chatId, principal.getId())) {
                throw new AccessDeniedException("You are not authorized to subscribe to chat " + chatId);
            }
        }
    }

    private UserPrincipal requirePrincipal(Principal user) {
        if (user instanceof UsernamePasswordAuthenticationToken auth
            && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal;
        }
        throw new AccessDeniedException("WebSocket session is not authenticated");
    }

    private String extractAuthorizationHeader(StompHeaderAccessor accessor) {
        List<String> headers = accessor.getNativeHeader("Authorization");
        if (headers == null || headers.isEmpty()) {
            headers = accessor.getNativeHeader("authorization");
        }
        return (headers != null && !headers.isEmpty()) ? headers.get(0) : null;
    }
}
