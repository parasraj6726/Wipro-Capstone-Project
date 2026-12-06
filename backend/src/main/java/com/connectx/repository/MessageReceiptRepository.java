package com.connectx.repository;

import com.connectx.entity.MessageReceipt;
import com.connectx.enums.ReceiptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageReceiptRepository extends JpaRepository<MessageReceipt, Long> {

    Optional<MessageReceipt> findByMessageIdAndUserId(Long messageId, Long userId);

    @Query("""
        SELECT mr FROM MessageReceipt mr
        JOIN FETCH mr.user
        WHERE mr.message.id IN :messageIds
        """)
    List<MessageReceipt> findByMessageIdInWithUser(@Param("messageIds") List<Long> messageIds);

    @Query("""
        SELECT COUNT(mr) FROM MessageReceipt mr
        WHERE mr.message.chat.id = :chatId
          AND mr.user.id = :userId
          AND mr.status <> com.connectx.enums.ReceiptStatus.READ
          AND mr.message.isDeleted = false
        """)
    long countUnreadByChatIdAndUserId(@Param("chatId") Long chatId, @Param("userId") Long userId);

    @Query("""
        SELECT mr FROM MessageReceipt mr
        JOIN FETCH mr.message m
        WHERE m.chat.id = :chatId
          AND mr.user.id = :userId
          AND mr.status <> com.connectx.enums.ReceiptStatus.READ
        """)
    List<MessageReceipt> findUnreadReceiptsByChatIdAndUserId(@Param("chatId") Long chatId, @Param("userId") Long userId);

    @Query("""
        SELECT mr FROM MessageReceipt mr
        JOIN FETCH mr.message m
        WHERE mr.user.id = :userId
          AND mr.status = :status
        """)
    List<MessageReceipt> findByUserIdAndStatus(@Param("userId") Long userId, @Param("status") ReceiptStatus status);
}
