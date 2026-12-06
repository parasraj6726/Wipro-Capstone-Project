package com.connectx.service;

import com.connectx.dto.DtoMapper;
import com.connectx.dto.request.AddParticipantsRequest;
import com.connectx.dto.request.CreateChatRequest;
import com.connectx.dto.response.ChatResponse;
import com.connectx.dto.response.MessageResponse;
import com.connectx.entity.*;
import com.connectx.enums.ChatType;
import com.connectx.enums.ParticipantRole;
import com.connectx.exception.BadRequestException;
import com.connectx.exception.ResourceNotFoundException;
import com.connectx.exception.UnauthorizedAccessException;
import com.connectx.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private final ChatRepository chatRepository;
    private final ChatParticipantRepository chatParticipantRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final MessageReceiptRepository messageReceiptRepository;

    public ChatService(
        ChatRepository chatRepository,
        ChatParticipantRepository chatParticipantRepository,
        UserRepository userRepository,
        MessageRepository messageRepository,
        MessageReceiptRepository messageReceiptRepository
    ) {
        this.chatRepository = chatRepository;
        this.chatParticipantRepository = chatParticipantRepository;
        this.userRepository = userRepository;
        this.messageRepository = messageRepository;
        this.messageReceiptRepository = messageReceiptRepository;
    }

    @Transactional
    public ChatResponse createChat(Long currentUserId, CreateChatRequest request) {
        User currentUser = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));

        List<Long> otherUserIds = request.getParticipantIds().stream()
            .filter(Objects::nonNull)
            .filter(id -> !id.equals(currentUserId))
            .distinct()
            .toList();

        if (otherUserIds.isEmpty()) {
            throw new BadRequestException("At least one other participant is required");
        }

        if (request.getChatType() == ChatType.PRIVATE) {
            if (otherUserIds.size() != 1) {
                throw new BadRequestException("Private chats must have exactly one other participant");
            }
            Long targetUserId = otherUserIds.get(0);
            User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + targetUserId));

            Optional<Chat> existing = chatRepository.findPrivateChatBetweenUsers(currentUserId, targetUserId);
            if (existing.isPresent()) {
                return buildChatResponse(existing.get(), currentUserId);
            }

            Chat chat = new Chat();
            chat.setChatType(ChatType.PRIVATE);
            Chat savedChat = chatRepository.save(chat);

            saveParticipant(savedChat, currentUser, ParticipantRole.MEMBER);
            saveParticipant(savedChat, targetUser, ParticipantRole.MEMBER);
            return buildChatResponse(savedChat, currentUserId);
        }

        if (request.getChatName() == null || request.getChatName().trim().isEmpty()) {
            throw new BadRequestException("Group chat name is required");
        }

        List<User> otherUsers = userRepository.findAllById(otherUserIds);
        if (otherUsers.size() != otherUserIds.size()) {
            throw new ResourceNotFoundException("One or more participant users were not found");
        }

        Chat groupChat = new Chat();
        groupChat.setChatType(ChatType.GROUP);
        groupChat.setChatName(request.getChatName().trim());
        Chat savedGroup = chatRepository.save(groupChat);

        saveParticipant(savedGroup, currentUser, ParticipantRole.ADMIN);
        for (User participant : otherUsers) {
            saveParticipant(savedGroup, participant, ParticipantRole.MEMBER);
        }

        return buildChatResponse(savedGroup, currentUserId);
    }

    @Transactional(readOnly = true)
    public List<ChatResponse> getUserChats(Long currentUserId) {
        List<Chat> chats = chatRepository.findChatsByUserId(currentUserId);
        if (chats.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> chatIds = chats.stream().map(Chat::getId).toList();
        Map<Long, List<ChatParticipant>> participantsByChat = chatParticipantRepository
            .findByChatIdInWithUser(chatIds)
            .stream()
            .collect(Collectors.groupingBy(cp -> cp.getChat().getId()));

        List<ChatResponse> responses = new ArrayList<>();
        for (Chat chat : chats) {
            List<ChatParticipant> participants = participantsByChat.getOrDefault(chat.getId(), List.of());
            MessageResponse lastMessage = messageRepository.findLatestMessageByChatId(chat.getId())
                .map(msg -> {
                    List<MessageReceipt> receipts = messageReceiptRepository.findByMessageIdInWithUser(List.of(msg.getId()));
                    return DtoMapper.toMessageResponse(msg, receipts);
                })
                .orElse(null);
            long unreadCount = messageReceiptRepository.countUnreadByChatIdAndUserId(chat.getId(), currentUserId);
            responses.add(DtoMapper.toChatResponse(chat, participants, lastMessage, unreadCount));
        }

        responses.sort((a, b) -> {
            Instant timeA = a.getLastMessage() != null ? a.getLastMessage().getCreatedAt() : a.getCreatedAt();
            Instant timeB = b.getLastMessage() != null ? b.getLastMessage().getCreatedAt() : b.getCreatedAt();
            return timeB.compareTo(timeA);
        });

        return responses;
    }

    @Transactional(readOnly = true)
    public ChatResponse getChatById(Long chatId, Long currentUserId) {
        Chat chat = chatRepository.findById(chatId)
            .orElseThrow(() -> new ResourceNotFoundException("Chat not found with id: " + chatId));
        assertParticipant(chatId, currentUserId);
        return buildChatResponse(chat, currentUserId);
    }

    @Transactional
    public ChatResponse addParticipants(Long chatId, Long currentUserId, AddParticipantsRequest request) {
        Chat chat = chatRepository.findById(chatId)
            .orElseThrow(() -> new ResourceNotFoundException("Chat not found with id: " + chatId));

        if (chat.getChatType() != ChatType.GROUP) {
            throw new BadRequestException("Participants can only be added to group chats");
        }

        ChatParticipant requester = chatParticipantRepository.findByChatIdAndUserId(chatId, currentUserId)
            .orElseThrow(() -> new UnauthorizedAccessException("You are not a participant of this chat"));

        if (requester.getRole() != ParticipantRole.ADMIN) {
            throw new UnauthorizedAccessException("Only group admins can add participants");
        }

        List<Long> candidateIds = request.getUserIds().stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();

        List<User> usersToAdd = userRepository.findAllById(candidateIds);
        if (usersToAdd.size() != candidateIds.size()) {
            throw new ResourceNotFoundException("One or more users were not found");
        }

        for (User user : usersToAdd) {
            if (!chatParticipantRepository.existsByChatIdAndUserId(chatId, user.getId())) {
                saveParticipant(chat, user, ParticipantRole.MEMBER);
            }
        }

        return buildChatResponse(chat, currentUserId);
    }

    public void assertParticipant(Long chatId, Long userId) {
        if (!chatParticipantRepository.existsByChatIdAndUserId(chatId, userId)) {
            throw new UnauthorizedAccessException("You do not have access to this conversation");
        }
    }

    private ChatParticipant saveParticipant(Chat chat, User user, ParticipantRole role) {
        ChatParticipant cp = new ChatParticipant();
        cp.setChat(chat);
        cp.setUser(user);
        cp.setRole(role);
        return chatParticipantRepository.save(cp);
    }

    private ChatResponse buildChatResponse(Chat chat, Long currentUserId) {
        List<ChatParticipant> participants = chatParticipantRepository.findByChatIdWithUser(chat.getId());
        MessageResponse lastMessage = messageRepository.findLatestMessageByChatId(chat.getId())
            .map(msg -> {
                List<MessageReceipt> receipts = messageReceiptRepository.findByMessageIdInWithUser(List.of(msg.getId()));
                return DtoMapper.toMessageResponse(msg, receipts);
            })
            .orElse(null);
        long unreadCount = messageReceiptRepository.countUnreadByChatIdAndUserId(chat.getId(), currentUserId);
        return DtoMapper.toChatResponse(chat, participants, lastMessage, unreadCount);
    }
}
