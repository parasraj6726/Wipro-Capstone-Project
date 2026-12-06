# ConnectX — Real-Time Chat Application

## 1. Project Introduction

**ConnectX** is a production-style, full-stack real-time messaging application built with **Java 17**, **Spring Boot 3**, **Spring Security + JWT**, **Spring WebSocket (STOMP)**, **MySQL 8+**, and **React 18 + Vite**. Inspired by WhatsApp Web and Discord, ConnectX delivers instant bidirectional communication, online/offline presence tracking, typing indicators, delivery/read receipts, group conversations, and file/image sharing inside a responsive dark/light-themed interface.

---

## 2. Problem Statement

Modern team and peer communication demands instantaneous message delivery, reliable persistence, conversation-level access control, and rich feedback (typing state, online presence, read receipts) without page reloads. Many basic chat demos rely solely on polling or unauthenticated WebSockets without relational persistence or authorization checks. ConnectX solves this by combining stateless JWT REST APIs, channel-level STOMP WebSocket authentication, and normalized MySQL persistence.

---

## 3. Project Objectives

- Implement secure user registration and login using **BCrypt** password hashing and **JWT** tokens.
- Enforce strict authorization so users can only access, subscribe to, and message conversations they belong to.
- Persist all messages and per-recipient delivery/read receipts in **MySQL 8+** before broadcasting over **STOMP**.
- Provide real-time presence (`ONLINE` / `OFFLINE`, `last_seen`), typing indicators, unread message counters, and read receipts (`SENT` -> `DELIVERED` -> `READ`).
- Support private 1-to-1 chats, group chats with admin participant management, message editing/soft deletion, image/file attachments, user profile updates, and dark/light themes.

---

## 4. Technology Stack

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 17, Spring Boot 3.5, Spring Web, Spring Security, Spring Data JPA, Hibernate, Spring WebSocket, STOMP, JJWT, Maven |
| **Frontend** | React 18, Vite 6, JavaScript (ES2022), HTML5, CSS3, Axios, React Router v7, Context API, `@stomp/stompjs`, `sockjs-client`, `lucide-react` |
| **Database** | MySQL 8+ (H2 in-memory MySQL mode for automated tests) |
| **Testing** | JUnit 5, Mockito, Spring Boot Test (`MockMvc`, `WebSocketStompClient`), Vitest, React Testing Library, Postman |

---

## 5. System Architecture

ConnectX uses a clean layered backend (`controller` -> `service` -> `repository` -> `entity`) paired with a modular React Context + Service frontend (`AuthContext`, `ChatContext`, `ThemeContext`, `api.js`, `websocketService.js`).

- Detailed architecture & STOMP sequence diagrams: [`docs/architecture.md`](docs/architecture.md)
- Postman collection: [`postman/ConnectX.postman_collection.json`](postman/ConnectX.postman_collection.json)

---

## 6. Database Schema & 7. ER Diagram

The normalized MySQL schema is defined in [`database/schema.sql`](database/schema.sql) and consists of five tables:
1. `users` — User accounts, BCrypt password hashes, avatar, bio, `status`, `last_seen`.
2. `chats` — `PRIVATE` and `GROUP` conversation metadata.
3. `chat_participants` — Membership join table with `role` (`ADMIN`, `MEMBER`) and unique `(chat_id, user_id)`.
4. `messages` — Text, image, and file messages with edit timestamps and `is_deleted` soft-delete flag.
5. `message_receipts` — Per-recipient delivery/read tracking (`SENT`, `DELIVERED`, `READ`) with unique `(message_id, user_id)`.

- Full Mermaid ER diagram and constraint documentation: [`docs/er-diagram.md`](docs/er-diagram.md)

---

## 8. API Documentation

### REST Endpoints

| Category | Method | Endpoint | Description |
| --- | --- | --- | --- |
| **Auth** | `POST` | `/api/auth/register` | Register a new account and return JWT |
| **Auth** | `POST` | `/api/auth/login` | Authenticate credentials and return JWT |
| **Auth** | `GET` | `/api/auth/me` | Get authenticated user profile |
| **Users** | `GET` | `/api/users` | List all other users |
| **Users** | `GET` | `/api/users/search?query=` | Search users by username or email |
| **Users** | `GET` | `/api/users/{id}` | Get user profile by ID |
| **Users** | `PUT` | `/api/users/profile` | Update username, bio, and avatar |
| **Chats** | `POST` | `/api/chats` | Create private (deduplicated) or group chat |
| **Chats** | `GET` | `/api/chats` | List user's conversations with last message & unread count |
| **Chats** | `GET` | `/api/chats/{chatId}` | Get conversation details (participants only) |
| **Chats** | `POST` | `/api/chats/{chatId}/participants` | Add members to group chat (admin only) |
| **Messages** | `GET` | `/api/chats/{chatId}/messages?page=0&size=30` | Fetch paginated message history |
| **Messages** | `POST` | `/api/chats/{chatId}/messages` | Send message via REST (also broadcasts over STOMP) |
| **Messages** | `POST` | `/api/chats/{chatId}/read` | Mark unread messages in chat as `READ` |
| **Messages** | `PUT` | `/api/messages/{messageId}` | Edit own message |
| **Messages** | `DELETE` | `/api/messages/{messageId}` | Soft-delete own message |
| **Files** | `POST` | `/api/files/upload` | Upload image or file attachment (max 10 MB) |

### STOMP WebSocket Destinations

- **Handshake endpoints**: `/ws` (SockJS) and `/ws-native` (raw WebSocket)
- **Authentication**: Pass `Authorization: Bearer <token>` in STOMP `CONNECT` headers
- **Publish (`/app`)**:
  - `/app/chat.send` — Persist & broadcast new message
  - `/app/chat.typing` — Broadcast typing state
  - `/app/chat.read` — Mark chat messages as read & broadcast receipt event
- **Subscribe**:
  - `/topic/chat/{chatId}` — Live messages, edits, and deletions (authorized participants only)
  - `/topic/chat/{chatId}/typing` — Typing indicator events
  - `/topic/chat/{chatId}/receipts` — Read receipt updates
  - `/user/queue/messages` — User-wide message notifications for sidebar & unread badges
  - `/topic/presence` — Global online/offline status updates

---

## 9. Installation & 10. MySQL Configuration

### Prerequisites
- **Java 17**
- **Node.js 18+ & npm**
- **MySQL 8+**

### Configure MySQL

1. Start your MySQL 8+ server on `localhost:3306`.
2. Run the schema script to create the `connectx` database and tables:
   ```sql
   SOURCE database/schema.sql;
   ```
3. Copy `backend/.env.example` to `backend/.env` (or export environment variables in your shell) and configure:
   ```env
   DB_URL=jdbc:mysql://localhost:3306/connectx?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   DB_USERNAME=root
   DB_PASSWORD=your_mysql_password
   JWT_SECRET=your_secure_random_secret_at_least_32_characters_long
   CORS_ALLOWED_ORIGINS=http://localhost:5173
   ```

---

## 11. Backend Execution Instructions

From `ConnectX/backend` (PowerShell):

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="replace_with_a_secure_random_32_plus_char_secret"
.\mvnw.cmd spring-boot:run
```

Run backend automated tests (uses H2 in MySQL compatibility mode):

```powershell
.\mvnw.cmd test
```

---

## 12. Frontend Execution Instructions

From `ConnectX/frontend`:

```powershell
npm install
npm run dev
```

Open `http://localhost:5173` in two separate browser windows (or a normal + incognito window) to test real-time messaging, typing indicators, presence, and read receipts across users.

Run frontend automated tests and production build:

```powershell
npm test
npm run build
```

---

## 13. Screenshots

_Add screenshots of the Login/Register screens, Dark & Light Chat Dashboard, Group Creation Modal, and File/Image Sharing views here once captured from your local deployment._

---

## 14. Future Enhancements

- External STOMP message broker (RabbitMQ / Redis Pub-Sub) for horizontal multi-instance scaling.
- Message reactions, replies/threads, and full-text message search.
- WebRTC voice/video calls and push notifications.
- Cloud object storage (S3 / GCS) for media attachments instead of local disk.
