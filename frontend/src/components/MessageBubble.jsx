import React, { useState } from 'react';
import { Check, CheckCheck, Download, Edit2, FileText, Trash2, X } from 'lucide-react';
import { formatFileSize, formatMessageTime } from '../utils/dateUtils';

export function MessageBubble({
  message,
  isOwn,
  isGroup,
  onEdit,
  onDelete,
}) {
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(message.content || '');
  const [saving, setSaving] = useState(false);

  const handleSaveEdit = async (e) => {
    e.preventDefault();
    if (!draft.trim()) return;
    setSaving(true);
    try {
      await onEdit(message.id, draft.trim());
      setEditing(false);
    } finally {
      setSaving(false);
    }
  };

  const renderReceiptIcon = () => {
    if (!isOwn || message.deleted) return null;
    if (message.overallStatus === 'READ') {
      return <CheckCheck size={14} style={{ color: '#38bdf8' }} aria-label="Read" />;
    }
    if (message.overallStatus === 'DELIVERED') {
      return <CheckCheck size={14} aria-label="Delivered" />;
    }
    return <Check size={14} aria-label="Sent" />;
  };

  return (
    <div className={`message-row ${isOwn ? 'sent' : 'received'}`}>
      {!isOwn && isGroup && (
        <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--accent-primary)', marginBottom: '0.2rem', marginLeft: '0.25rem' }}>
          {message.senderUsername}
        </span>
      )}

      <div className="message-bubble">
        {message.deleted ? (
          <span style={{ fontStyle: 'italic', opacity: 0.78 }}>This message was deleted</span>
        ) : editing ? (
          <form onSubmit={handleSaveEdit} style={{ display: 'flex', gap: '0.4rem', alignItems: 'center', minWidth: 220 }}>
            <input
              type="text"
              className="input-field"
              style={{ padding: '0.35rem 0.6rem', fontSize: '0.88rem' }}
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Escape') {
                  setEditing(false);
                  setDraft(message.content || '');
                }
              }}
              autoFocus
            />
            <button type="submit" className="btn btn-secondary" style={{ padding: '0.35rem 0.6rem', fontSize: '0.78rem' }} disabled={saving}>
              Save
            </button>
            <button
              type="button"
              className="btn-ghost"
              onClick={() => {
                setEditing(false);
                setDraft(message.content || '');
              }}
              aria-label="Cancel edit"
              style={{ color: isOwn ? '#fff' : undefined }}
            >
              <X size={15} />
            </button>
          </form>
        ) : (
          <>
            {message.messageType === 'IMAGE' && message.attachmentUrl && (
              <a
                href={message.attachmentUrl}
                target="_blank"
                rel="noopener noreferrer"
                style={{ display: 'block', marginBottom: message.content ? '0.45rem' : 0 }}
              >
                <img
                  src={message.attachmentUrl}
                  alt={message.attachmentName || 'Shared image'}
                  style={{
                    maxWidth: '280px',
                    maxHeight: '240px',
                    borderRadius: '10px',
                    display: 'block',
                    objectFit: 'cover',
                  }}
                />
              </a>
            )}

            {message.messageType === 'FILE' && message.attachmentUrl && (
              <a
                href={message.attachmentUrl}
                download={message.attachmentName || 'attachment'}
                target="_blank"
                rel="noopener noreferrer"
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.6rem',
                  padding: '0.5rem 0.7rem',
                  borderRadius: '10px',
                  backgroundColor: isOwn ? 'rgba(255, 255, 255, 0.14)' : 'var(--bg-surface)',
                  color: 'inherit',
                  marginBottom: message.content ? '0.45rem' : 0,
                  textDecoration: 'none',
                }}
              >
                <FileText size={20} />
                <div style={{ minWidth: 0, flex: 1 }}>
                  <div style={{ fontSize: '0.85rem', fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {message.attachmentName || 'Download file'}
                  </div>
                  {message.attachmentSize != null && (
                    <div style={{ fontSize: '0.72rem', opacity: 0.8 }}>
                      {formatFileSize(message.attachmentSize)}
                    </div>
                  )}
                </div>
                <Download size={16} />
              </a>
            )}

            {message.content && <div style={{ whiteSpace: 'pre-wrap' }}>{message.content}</div>}
          </>
        )}

        <div className="message-meta">
          <span>{formatMessageTime(message.createdAt)}</span>
          {message.updatedAt && !message.deleted && <span>· edited</span>}
          {renderReceiptIcon()}
        </div>
      </div>

      {isOwn && !message.deleted && !editing && (
        <div className="message-actions">
          {message.content && (
            <button
              type="button"
              className="btn-ghost"
              onClick={() => {
                setDraft(message.content || '');
                setEditing(true);
              }}
              title="Edit message"
              aria-label="Edit message"
            >
              <Edit2 size={13} />
            </button>
          )}
          <button
            type="button"
            className="btn-ghost"
            onClick={() => onDelete(message.id)}
            title="Delete message"
            aria-label="Delete message"
          >
            <Trash2 size={13} />
          </button>
        </div>
      )}
    </div>
  );
}

export default MessageBubble;
