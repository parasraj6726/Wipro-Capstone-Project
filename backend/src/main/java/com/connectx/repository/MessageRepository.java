package com.connectx.repository;

import com.connectx.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("""
        SELECT m FROM Message m
        JOIN FETCH m.sender
        WHERE m.chat.id = :chatId
        ORDER BY m.createdAt DESC, m.id DESC
        """)
    Page<Message> findByChatIdOrderByCreatedAtDesc(@Param("chatId") Long chatId, Pageable pageable);

    @Query("""
        SELECT m FROM Message m
        JOIN FETCH m.sender
        WHERE m.chat.id = :chatId
        ORDER BY m.createdAt DESC, m.id DESC
        """)
    List<Message> findTopMessagesByChatId(@Param("chatId") Long chatId, Pageable pageable);

    default Optional<Message> findLatestMessageByChatId(Long chatId) {
        List<Message> list = findTopMessagesByChatId(chatId, Pageable.ofSize(1));
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Query("""
        SELECT m FROM Message m
        JOIN FETCH m.sender
        JOIN FETCH m.chat
        WHERE m.id = :messageId
        """)
    Optional<Message> findByIdWithDetails(@Param("messageId") Long messageId);
}
