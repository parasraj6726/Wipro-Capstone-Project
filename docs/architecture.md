# ConnectX System Architecture

ConnectX follows a clean, layered full-stack architecture separating the React SPA client, stateless JWT REST controllers, STOMP WebSocket messaging broker, service/business layer, and MySQL persistence layer.

## High-Level Architecture Diagram

```mermaid
flowchart LR
    subgraph Client ["Frontend (React 18 + Vite)"]
        UI["Pages & Components\n(Dashboard, ChatWindow, Sidebar)"]
        CTX["Context API\n(AuthContext, ChatContext, ThemeContext)"]
        AX["Axios HTTP Client\n(JWT Interceptor)"]
        STOMP["@stomp/stompjs + SockJS\n(Auto-Reconnect Client)"]
        UI --> CTX
        CTX --> AX
        CTX --> STOMP
    end

    subgraph Backend ["Backend (Spring Boot 3 + Java 17)"]
        SEC["Spring Security + JWT Filter\n(Stateless Auth + CORS)"]
        WSSEC["WebSocketAuthChannelInterceptor\n(STOMP CONNECT / SUBSCRIBE Auth)"]
        CTRL["REST Controllers\n(Auth, User, Chat, Message, File)"]
        WSCTRL["StompChatController\n(/app/chat.send, typing, read)"]
        SVC["Service Layer\n(Auth, User, Chat, Message, Presence, FileStorage)"]
        BROKER["Simple STOMP Broker\n(/topic/*, /user/queue/*)"]
        REPO["Spring Data JPA Repositories"]

        AX --> SEC --> CTRL --> SVC
        STOMP --> WSSEC --> WSCTRL --> SVC
        SVC --> BROKER --> STOMP
        SVC --> REPO
    end

    subgraph Storage ["Persistence & Files"]
        DB[("MySQL 8+\n(users, chats, chat_participants,\nmessages, message_receipts)")]
        FS["Local Upload Storage\n(/uploads/**)"]
    end

    REPO --> DB
    SVC --> FS
```

## Real-Time Message Flow

```mermaid
sequenceDiagram
    participant Alice as Alice (Browser)
    participant Interceptor as WebSocketAuthChannelInterceptor
    participant StompCtrl as StompChatController
    participant MsgSvc as MessageService
    participant DB as MySQL 8+
    participant Broker as STOMP Broker
    participant Bob as Bob (Browser)

    Alice->>Interceptor: CONNECT (Authorization: Bearer JWT)
    Interceptor-->>Alice: CONNECTED (UserPrincipal attached)
    Bob->>Interceptor: SUBSCRIBE /topic/chat/42
    Interceptor->>DB: Verify chat_participants(42, Bob)
    Interceptor-->>Bob: Subscribed
    Alice->>StompCtrl: SEND /app/chat.send {chatId: 42, content: "Hello"}
    StompCtrl->>MsgSvc: sendMessage(42, Alice, request)
    MsgSvc->>DB: Persist Message + MessageReceipts (SENT/DELIVERED)
    DB-->>MsgSvc: Saved entities
    MsgSvc-->>StompCtrl: MessageResponse DTO
    StompCtrl->>Broker: Broadcast to /topic/chat/42 & /user/*/queue/messages
    Broker-->>Bob: MESSAGE (MessageResponse)
    Bob->>StompCtrl: SEND /app/chat.read {chatId: 42}
    StompCtrl->>MsgSvc: markChatAsRead(42, Bob)
    MsgSvc->>DB: Update MessageReceipts -> READ
    StompCtrl->>Broker: Broadcast ReadReceiptEvent -> /topic/chat/42/receipts
    Broker-->>Alice: MESSAGE (READ tick update)
```
