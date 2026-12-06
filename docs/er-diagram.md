# ConnectX Entity-Relationship Diagram

## ER Diagram

```mermaid
erDiagram
    USERS ||--o{ CHAT_PARTICIPANTS : "participates in"
    CHATS ||--o{ CHAT_PARTICIPANTS : "includes"
    CHATS ||--o{ MESSAGES : "contains"
    USERS ||--o{ MESSAGES : "authors"
    MESSAGES ||--o{ MESSAGE_RECEIPTS : "has status per recipient"
    USERS ||--o{ MESSAGE_RECEIPTS : "receives"

    USERS {
        BIGINT id PK
        VARCHAR username UK
        VARCHAR email UK
        VARCHAR password
        VARCHAR profile_picture
        VARCHAR bio
        ENUM status "ONLINE | OFFLINE"
        DATETIME last_seen
        DATETIME created_at
    }

    CHATS {
        BIGINT id PK
        VARCHAR chat_name
        ENUM chat_type "PRIVATE | GROUP"
        DATETIME created_at
    }

    CHAT_PARTICIPANTS {
        BIGINT id PK
        BIGINT chat_id FK
        BIGINT user_id FK
        ENUM role "ADMIN | MEMBER"
        DATETIME joined_at
    }

    MESSAGES {
        BIGINT id PK
        BIGINT chat_id FK
        BIGINT sender_id FK
        TEXT content
        ENUM message_type "TEXT | IMAGE | FILE | SYSTEM"
        VARCHAR attachment_url
        VARCHAR attachment_name
        BIGINT attachment_size
        DATETIME created_at
        DATETIME updated_at
        BOOLEAN is_deleted
    }

    MESSAGE_RECEIPTS {
        BIGINT id PK
        BIGINT message_id FK
        BIGINT user_id FK
        ENUM status "SENT | DELIVERED | READ"
        DATETIME updated_at
    }
```

## Key Constraints & Indexes

- `users`: Unique constraints on `username` and `email`; index on `status`.
- `chat_participants`: Composite unique constraint `(chat_id, user_id)` preventing duplicate membership; index on `user_id`.
- `messages`: Composite index `(chat_id, created_at)` for paginated history retrieval; index on `sender_id`.
- `message_receipts`: Composite unique constraint `(message_id, user_id)` ensuring one receipt record per recipient per message; composite index `(user_id, status)` for fast unread count aggregation.
