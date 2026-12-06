package com.connectx.entity;

import com.connectx.enums.ReceiptStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "message_receipts",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_message_receipts_msg_user", columnNames = {"message_id", "user_id"})
    },
    indexes = {
        @Index(name = "idx_message_receipts_user_status", columnList = "user_id, status")
    }
)
public class MessageReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "message_id", nullable = false)
    private Message message;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReceiptStatus status = ReceiptStatus.SENT;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public MessageReceipt() {}

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
        if (this.status == null) {
            this.status = ReceiptStatus.SENT;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Message getMessage() {
        return message;
    }

    public void setMessage(Message message) {
        this.message = message;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public ReceiptStatus getStatus() {
        return status;
    }

    public void setStatus(ReceiptStatus status) {
        this.status = status;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
