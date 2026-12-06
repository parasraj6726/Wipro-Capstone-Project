import React, { useEffect, useRef, useState } from 'react';
import { ArrowLeft, MessageSquare, UserPlus, Users } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getChatDisplayInfo, useChat } from '../context/ChatContext';
import { Avatar } from './Avatar';
import { OnlineStatus } from './OnlineStatus';
import { MessageBubble } from './MessageBubble';
import { ChatInput } from './ChatInput';
import { CreateGroupModal } from './CreateGroupModal';

export function ChatWindow() {
  const { user } = useAuth();
  const {
    activeChat,
    activeMessages,
    activeTypingUsers,
    activeHasMore,
    loadingMessages,
    selectChat,
    loadOlderMessages,
    sendMessage,
    editMessage,
    deleteMessage,
    sendTyping,
    addGroupParticipants,
    addToast,
  } = useChat();

  const [addMembersOpen, setAddMembersOpen] = useState(false);
  const messagesEndRef = useRef(null);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [activeChat?.id, activeMessages.length]);

  if (!activeChat) {
    return (
      <section className="chat-window">
        <div className="empty-state">
          <div className="brand-badge" style={{ width: 60, height: 60, borderRadius: 18 }}>
            <MessageSquare size={28} />
          </div>
          <h2 style={{ margin: '0 0 0.4rem', color: 'var(--text-primary)' }}>
            Welcome to ConnectX
          </h2>
          <p style={{ maxWidth: 360, margin: 0, lineHeight: 1.5 }}>
            Select a conversation from the sidebar or search for teammates to start chatting in real time.
          </p>
        </div>
      </section>
    );
  }

  const { title, avatarSrc, otherUser } = getChatDisplayInfo(activeChat, user?.id);
  const isGroup = activeChat.chatType === 'GROUP';
  const myParticipant = activeChat.participants?.find((p) => p.userId === user?.id);
  const isGroupAdmin = isGroup && myParticipant?.role === 'ADMIN';
  const participantIds = (activeChat.participants || []).map((p) => p.userId);

  const typingText =
    activeTypingUsers.length === 1
      ? `${activeTypingUsers[0]} is typing...`
      : activeTypingUsers.length > 1
        ? `${activeTypingUsers.join(', ')} are typing...`
        : '';

  return (
    <section className="chat-window">
      <div className="chat-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', minWidth: 0 }}>
          <button
            type="button"
            className="btn-ghost mobile-back-btn"
            onClick={() => selectChat(null)}
            aria-label="Back to conversations"
          >
            <ArrowLeft size={20} />
          </button>

          {isGroup ? (
            <span className="avatar" style={{ width: 40, height: 40, backgroundColor: 'var(--accent-primary)' }}>
              <Users size={19} />
            </span>
          ) : (
            <Avatar
              name={title}
              src={avatarSrc}
              size={40}
              showStatus
              status={otherUser?.status || 'OFFLINE'}
            />
          )}

          <div style={{ minWidth: 0 }}>
            <div style={{ fontWeight: 700, fontSize: '1rem', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
              {title}
            </div>
            {isGroup ? (
              <div style={{ fontSize: '0.78rem', color: 'var(--text-secondary)' }}>
                {activeChat.participants?.length || 0} members
              </div>
            ) : (
              <OnlineStatus status={otherUser?.status} lastSeen={otherUser?.lastSeen} />
            )}
          </div>
        </div>

        {isGroupAdmin && (
          <button
            type="button"
            className="btn btn-secondary"
            style={{ padding: '0.45rem 0.75rem', fontSize: '0.82rem' }}
            onClick={() => setAddMembersOpen(true)}
          >
            <UserPlus size={15} />
            <span>Add Members</span>
          </button>
        )}
      </div>

      <div className="chat-messages">
        {activeHasMore && (
          <div style={{ textAlign: 'center', marginBottom: '0.5rem' }}>
            <button
              type="button"
              className="btn btn-secondary"
              style={{ padding: '0.35rem 0.85rem', fontSize: '0.8rem' }}
              onClick={() => loadOlderMessages(activeChat.id)}
            >
              Load older messages
            </button>
          </div>
        )}

        {loadingMessages ? (
          <div className="empty-state">
            <p>Loading message history...</p>
          </div>
        ) : activeMessages.length === 0 ? (
          <div className="empty-state">
            <p style={{ margin: 0 }}>
              No messages yet in <strong>{title}</strong>. Say hello!
            </p>
          </div>
        ) : (
          activeMessages.map((msg) => (
            <MessageBubble
              key={msg.id}
              message={msg}
              isOwn={msg.senderId === user?.id}
              isGroup={isGroup}
              onEdit={editMessage}
              onDelete={deleteMessage}
            />
          ))
        )}
        <div ref={messagesEndRef} />
      </div>

      {typingText && <div className="typing-indicator">{typingText}</div>}

      <ChatInput
        chatId={activeChat.id}
        onSendMessage={(payload) => sendMessage(activeChat.id, payload)}
        onTyping={(typing) => sendTyping(activeChat.id, typing)}
        onError={(msg) => addToast(msg, 'error')}
      />

      <CreateGroupModal
        isOpen={addMembersOpen}
        onClose={() => setAddMembersOpen(false)}
        mode="add"
        title={`Add Members to ${title}`}
        excludeUserIds={participantIds}
        onSubmit={(_, userIds) => addGroupParticipants(activeChat.id, userIds)}
      />
    </section>
  );
}

export default ChatWindow;
