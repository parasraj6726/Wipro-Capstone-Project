package com.connectx.repository;

import com.connectx.entity.Chat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatRepository extends JpaRepository<Chat, Long> {

    @Query("""
        SELECT DISTINCT c FROM Chat c
        JOIN c.participants p
        WHERE p.user.id = :userId
        ORDER BY c.createdAt DESC
        """)
    List<Chat> findChatsByUserId(@Param("userId") Long userId);

    @Query("""
        SELECT c FROM Chat c
        WHERE c.chatType = com.connectx.enums.ChatType.PRIVATE
          AND EXISTS (SELECT 1 FROM ChatParticipant p1 WHERE p1.chat = c AND p1.user.id = :userAId)
          AND EXISTS (SELECT 1 FROM ChatParticipant p2 WHERE p2.chat = c AND p2.user.id = :userBId)
        """)
    Optional<Chat> findPrivateChatBetweenUsers(@Param("userAId") Long userAId, @Param("userBId") Long userBId);
}
