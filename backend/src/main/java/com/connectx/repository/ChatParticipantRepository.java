package com.connectx.repository;

import com.connectx.entity.ChatParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatParticipantRepository extends JpaRepository<ChatParticipant, Long> {

    boolean existsByChatIdAndUserId(Long chatId, Long userId);

    Optional<ChatParticipant> findByChatIdAndUserId(Long chatId, Long userId);

    @Query("""
        SELECT cp FROM ChatParticipant cp
        JOIN FETCH cp.user
        WHERE cp.chat.id = :chatId
        ORDER BY cp.joinedAt ASC
        """)
    List<ChatParticipant> findByChatIdWithUser(@Param("chatId") Long chatId);

    @Query("""
        SELECT cp FROM ChatParticipant cp
        JOIN FETCH cp.user
        WHERE cp.chat.id IN :chatIds
        """)
    List<ChatParticipant> findByChatIdInWithUser(@Param("chatIds") List<Long> chatIds);

    @Query("SELECT cp.chat.id FROM ChatParticipant cp WHERE cp.user.id = :userId")
    List<Long> findChatIdsByUserId(@Param("userId") Long userId);
}
