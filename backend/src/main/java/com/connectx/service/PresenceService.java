package com.connectx.service;

import com.connectx.dto.websocket.PresenceEvent;
import com.connectx.entity.User;
import com.connectx.enums.UserStatus;
import com.connectx.repository.UserRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PresenceService {

    private final Map<Long, Set<String>> activeUserSessions = new ConcurrentHashMap<>();
    private final UserRepository userRepository;
    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;

    public PresenceService(
        UserRepository userRepository,
        MessageService messageService,
        SimpMessagingTemplate messagingTemplate
    ) {
        this.userRepository = userRepository;
        this.messageService = messageService;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public void handleUserConnected(Long userId, String sessionId) {
        if (userId == null || sessionId == null) {
            return;
        }
        Set<String> sessions = activeUserSessions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet());
        boolean becameOnline = sessions.isEmpty();
        sessions.add(sessionId);

        if (becameOnline) {
            userRepository.findById(userId).ifPresent(user -> {
                user.setStatus(UserStatus.ONLINE);
                user.setLastSeen(Instant.now());
                User saved = userRepository.save(user);
                messageService.markSentMessagesDeliveredForUser(userId);
                messagingTemplate.convertAndSend(
                    "/topic/presence",
                    new PresenceEvent(saved.getId(), saved.getUsername(), UserStatus.ONLINE, saved.getLastSeen())
                );
            });
        }
    }

    @Transactional
    public void handleUserDisconnected(Long userId, String sessionId) {
        if (userId == null || sessionId == null) {
            return;
        }
        Set<String> sessions = activeUserSessions.get(userId);
        if (sessions == null) {
            return;
        }
        sessions.remove(sessionId);
        if (sessions.isEmpty()) {
            activeUserSessions.remove(userId, sessions);
            userRepository.findById(userId).ifPresent(user -> {
                Instant now = Instant.now();
                user.setStatus(UserStatus.OFFLINE);
                user.setLastSeen(now);
                User saved = userRepository.save(user);
                messagingTemplate.convertAndSend(
                    "/topic/presence",
                    new PresenceEvent(saved.getId(), saved.getUsername(), UserStatus.OFFLINE, now)
                );
            });
        }
    }

    public boolean isUserOnline(Long userId) {
        Set<String> sessions = activeUserSessions.get(userId);
        return sessions != null && !sessions.isEmpty();
    }
}
