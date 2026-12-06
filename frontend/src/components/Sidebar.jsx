import React from 'react';
import { Users, MessageSquarePlus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getChatDisplayInfo, useChat } from '../context/ChatContext';
import { formatChatTimestamp } from '../utils/dateUtils';
import { Avatar } from './Avatar';
import { UserSearch } from './UserSearch';

function formatLastMessagePreview(chat, currentUserId) {
  const msg = chat.lastMessage;
  if (!msg) return 'No messages yet';
  if (msg.deleted) return 'This message was deleted';

  const prefix = msg.senderId === currentUserId
    ? 'You: '
    : chat.chatType === 'GROUP'
      ? `${msg.senderUsername}: `
      : '';

  if (msg.messageType === 'IMAGE' && !msg.content) return `${prefix}📷 Image`;
  if (msg.messageType === 'FILE' && !msg.content) return `${prefix}📎 ${msg.attachmentName || 'File'}`;
  return `${prefix}${msg.content || ''}`;
}

export function Sidebar({ onOpenCreateGroup }) {
  const { user } = useAuth();
  const { chats, activeChatId, selectChat, startPrivateChat, loadingChats } = useChat();

  return (
    <aside className="sidebar-panel">
      <div className="sidebar-section">
        <div className="sidebar-profile-card" style={{ marginBottom: '0.75rem' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', minWidth: 0 }}>
            <Avatar name={user?.username} src={user?.profilePicture} size={38} showStatus status="ONLINE" />
            <div style={{ minWidth: 0 }}>
              <div style={{ fontWeight: 700, fontSize: '0.94rem', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                {user?.username}
              </div>
              <div style={{ fontSize: '0.76rem', color: 'var(--status-online)', fontWeight: 500 }}>
                Online
              </div>
            </div>
          </div>
          <button
            type="button"
            className="btn btn-secondary"
            style={{ padding: '0.45rem 0.7rem', fontSize: '0.8rem' }}
            onClick={onOpenCreateGroup}
            title="New Group Chat"
          >
            <Users size={15} />
            <span>Group</span>
          </button>
        </div>

        <UserSearch onSelectUser={startPrivateChat} />
      </div>

      <div className="sidebar-list">
        {loadingChats ? (
          <div style={{ padding: '1.25rem', textAlign: 'center', color: 'var(--text-secondary)', fontSize: '0.88rem' }}>
            Loading conversations...
          </div>
        ) : chats.length === 0 ? (
          <div className="empty-state" style={{ padding: '2.5rem 1.2rem' }}>
            <MessageSquarePlus size={36} style={{ color: 'var(--text-muted)', marginBottom: '0.75rem' }} />
            <div style={{ fontWeight: 600, marginBottom: '0.35rem', color: 'var(--text-primary)' }}>
              No conversations yet
            </div>
            <div style={{ fontSize: '0.84rem' }}>
              Search for a user above or start a group chat to begin messaging.
            </div>
          </div>
        ) : (
          chats.map((chat) => {
            const { title, avatarSrc, otherUser } = getChatDisplayInfo(chat, user?.id);
            const isActive = chat.id === activeChatId;
            const timeSource = chat.lastMessage?.createdAt || chat.createdAt;

            return (
              <button
                key={chat.id}
                type="button"
                className={`chat-item ${isActive ? 'active' : ''}`}
                onClick={() => selectChat(chat.id)}
              >
                {chat.chatType === 'GROUP' ? (
                  <span
                    className="avatar"
                    style={{ width: 42, height: 42, backgroundColor: 'var(--accent-primary)' }}
                  >
                    <Users size={19} />
                  </span>
                ) : (
                  <Avatar
                    name={title}
                    src={avatarSrc}
                    size={42}
                    showStatus
                    status={otherUser?.status || 'OFFLINE'}
                  />
                )}

                <div className="chat-item-body">
                  <div className="chat-item-top">
                    <span className="chat-item-title">{title}</span>
                    <span className="chat-item-time">{formatChatTimestamp(timeSource)}</span>
                  </div>
                  <div className="chat-item-bottom">
                    <span className="chat-item-preview">{formatLastMessagePreview(chat, user?.id)}</span>
                    {chat.unreadCount > 0 && (
                      <span className="unread-badge" aria-label={`${chat.unreadCount} unread messages`}>
                        {chat.unreadCount > 99 ? '99+' : chat.unreadCount}
                      </span>
                    )}
                  </div>
                </div>
              </button>
            );
          })
        )}
      </div>
    </aside>
  );
}

export default Sidebar;
