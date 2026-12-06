import React, { useEffect, useRef, useState } from 'react';
import { FileText, Paperclip, Send, X } from 'lucide-react';
import { chatService } from '../services/chatService';
import { extractErrorMessage } from '../services/api';
import { formatFileSize } from '../utils/dateUtils';

export function ChatInput({ chatId, onSendMessage, onTyping, onError }) {
  const [text, setText] = useState('');
  const [attachment, setAttachment] = useState(null);
  const [uploading, setUploading] = useState(false);
  const [sending, setSending] = useState(false);
  const fileInputRef = useRef(null);
  const typingTimerRef = useRef(null);
  const isTypingRef = useRef(false);

  useEffect(() => {
    setText('');
    setAttachment(null);
    if (typingTimerRef.current) clearTimeout(typingTimerRef.current);
    isTypingRef.current = false;
  }, [chatId]);

  const stopTyping = () => {
    if (typingTimerRef.current) clearTimeout(typingTimerRef.current);
    if (isTypingRef.current) {
      isTypingRef.current = false;
      onTyping(false);
    }
  };

  const handleTextChange = (e) => {
    const val = e.target.value;
    setText(val);

    if (!val.trim()) {
      stopTyping();
      return;
    }

    if (!isTypingRef.current) {
      isTypingRef.current = true;
      onTyping(true);
    }

    if (typingTimerRef.current) clearTimeout(typingTimerRef.current);
    typingTimerRef.current = setTimeout(() => {
      stopTyping();
    }, 2000);
  };

  const handleFilePick = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    setUploading(true);
    try {
      const uploaded = await chatService.uploadFile(file);
      setAttachment(uploaded);
    } catch (err) {
      onError?.(extractErrorMessage(err, 'Failed to upload file'));
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const trimmed = text.trim();
    if (!trimmed && !attachment) return;

    setSending(true);
    stopTyping();
    try {
      await onSendMessage({
        content: trimmed || null,
        messageType: attachment ? attachment.messageType : 'TEXT',
        attachmentUrl: attachment?.url || null,
        attachmentName: attachment?.fileName || null,
        attachmentSize: attachment?.fileSize || null,
      });
      setText('');
      setAttachment(null);
    } catch {
      // handled by ChatContext toast
    } finally {
      setSending(false);
    }
  };

  return (
    <div>
      {attachment && (
        <div
          style={{
            padding: '0.55rem 1.25rem',
            backgroundColor: 'var(--bg-surface)',
            borderTop: '1px solid var(--border-subtle)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: '0.75rem',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', minWidth: 0 }}>
            {attachment.messageType === 'IMAGE' ? (
              <img
                src={attachment.url}
                alt={attachment.fileName}
                style={{ width: 40, height: 40, borderRadius: 8, objectFit: 'cover' }}
              />
            ) : (
              <FileText size={22} style={{ color: 'var(--accent-primary)' }} />
            )}
            <div style={{ minWidth: 0 }}>
              <div style={{ fontSize: '0.85rem', fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                {attachment.fileName}
              </div>
              <div style={{ fontSize: '0.74rem', color: 'var(--text-secondary)' }}>
                {formatFileSize(attachment.fileSize)}
              </div>
            </div>
          </div>
          <button
            type="button"
            className="btn-ghost"
            onClick={() => setAttachment(null)}
            aria-label="Remove attachment"
          >
            <X size={16} />
          </button>
        </div>
      )}

      <form className="chat-input-bar" onSubmit={handleSubmit}>
        <input
          ref={fileInputRef}
          type="file"
          style={{ display: 'none' }}
          onChange={handleFilePick}
          aria-label="Attach file"
        />
        <button
          type="button"
          className="btn-ghost"
          onClick={() => fileInputRef.current?.click()}
          disabled={uploading || sending}
          title="Attach image or file"
          aria-label="Attach image or file"
        >
          <Paperclip size={19} />
        </button>

        <input
          type="text"
          className="input-field"
          placeholder={uploading ? 'Uploading attachment...' : 'Type a message...'}
          value={text}
          onChange={handleTextChange}
          disabled={sending}
          aria-label="Message input"
        />

        <button
          type="submit"
          className="btn btn-primary"
          disabled={sending || uploading || (!text.trim() && !attachment)}
          aria-label="Send message"
        >
          <Send size={17} />
          <span>Send</span>
        </button>
      </form>
    </div>
  );
}

export default ChatInput;
