import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from './AuthContext';
import { chatService } from '../services/chatService';
import { websocketService } from '../services/websocketService';
import { extractErrorMessage } from '../services/api';

const ChatContext = createContext(null);

export function getChatDisplayInfo(chat, currentUserId) {
  if (!chat) return { title: 'Unknown', avatarSrc: null, otherUser: null };
  if (chat.chatType === 'GROUP') {
    return {
      title: chat.chatName || 'Group Chat',
      avatarSrc: null,
      otherUser: null,
    };
  }
  const other = chat.participants?.find((p) => p.userId !== currentUserId) || chat.participants?.[0];
  return {
    title: other?.username || 'Direct Message',
    avatarSrc: other?.profilePicture || null,
    otherUser: other || null,
  };
}

export function ChatProvider({ children }) {
  const { user, token } = useAuth();
  const [chats, setChats] = useState([]);
  const [activeChatId, setActiveChatId] = useState(null);
  const [messagesByChat, setMessagesByChat] = useState({});
  const [paginationByChat, setPaginationByChat] = useState({});
  const [typingByChat, setTypingByChat] = useState({});
  const [wsConnected, setWsConnected] = useState(false);
  const [loadingChats, setLoadingChats] = useState(false);
  const [loadingMessages, setLoadingMessages] = useState(false);
  const [toasts, setToasts] = useState([]);

  const activeChatIdRef = useRef(activeChatId);
  activeChatIdRef.current = activeChatId;
  const typingTimeoutsRef = useRef({});

  const dismissToast = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const addToast = useCallback((message, type = 'error') => {
    const id = `${Date.now()}-${Math.random()}`;
    setToasts((prev) => [...prev, { id, message, type }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 4500);
  }, []);

  const refreshChats = useCallback(async () => {
    if (!user) return;
    setLoadingChats(true);
    try {
      const list = await chatService.getChats();
      setChats(list);
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to load conversations'));
    } finally {
      setLoadingChats(false);
    }
  }, [user, addToast]);

  const upsertMessageInState = useCallback((chatId, msg) => {
    setMessagesByChat((prev) => {
      const existing = prev[chatId] || [];
      const index = existing.findIndex((m) => m.id === msg.id);
      let nextList;
      if (index >= 0) {
        nextList = [...existing];
        nextList[index] = msg;
      } else {
        nextList = [...existing, msg];
      }
      return { ...prev, [chatId]: nextList };
    });
  }, []);

  const updateChatSummary = useCallback((msg, isFromSelf, isActive) => {
    setChats((prev) => {
      const idx = prev.findIndex((c) => c.id === msg.chatId);
      if (idx === -1) {
        refreshChats();
        return prev;
      }
      const current = prev[idx];
      const nextUnread = isFromSelf || isActive ? 0 : (current.unreadCount || 0) + 1;
      const updated = {
        ...current,
        lastMessage: msg,
        unreadCount: nextUnread,
      };
      const others = prev.filter((c) => c.id !== msg.chatId);
      return [updated, ...others];
    });
  }, [refreshChats]);

  useEffect(() => {
    if (!user) return;
    refreshChats();
  }, [user, refreshChats]);

  // Global WebSocket connection & user-wide subscriptions
  useEffect(() => {
    if (!token || !user) return undefined;

    websocketService.connect(token);
    const unsubConn = websocketService.onConnectionChange(setWsConnected);

    const unsubPresence = websocketService.subscribe('presence', '/topic/presence', (event) => {
      setChats((prev) =>
        prev.map((chat) => ({
          ...chat,
          participants: chat.participants?.map((p) =>
            p.userId === event.userId
              ? { ...p, status: event.status, lastSeen: event.lastSeen }
              : p
          ),
        }))
      );
    });

    const unsubUserQueue = websocketService.subscribe('user-messages', '/user/queue/messages', (msg) => {
      const isFromSelf = msg.senderId === user.id;
      const isActive = activeChatIdRef.current === msg.chatId;
      upsertMessageInState(msg.chatId, msg);
      updateChatSummary(msg, isFromSelf, isActive);

      if (isActive && !isFromSelf) {
        if (!websocketService.sendReadReceipt(msg.chatId)) {
          chatService.markAsRead(msg.chatId).catch(() => {});
        }
      }
    });

    return () => {
      unsubConn();
      unsubPresence();
      unsubUserQueue();
      websocketService.disconnect();
    };
  }, [token, user, upsertMessageInState, updateChatSummary]);

  // Active chat subscriptions (messages, typing, read receipts)
  useEffect(() => {
    if (!activeChatId || !user) return undefined;

    const chatTopicKey = `chat-${activeChatId}`;
    const typingTopicKey = `typing-${activeChatId}`;
    const receiptTopicKey = `receipts-${activeChatId}`;

    const unsubChat = websocketService.subscribe(chatTopicKey, `/topic/chat/${activeChatId}`, (msg) => {
      upsertMessageInState(activeChatId, msg);
      setChats((prev) =>
        prev.map((chat) => {
          if (chat.id !== activeChatId) return chat;
          const isLatest = !chat.lastMessage || chat.lastMessage.id === msg.id || new Date(msg.createdAt) >= new Date(chat.lastMessage.createdAt);
          return isLatest ? { ...chat, lastMessage: msg, unreadCount: 0 } : chat;
        })
      );

      if (msg.senderId !== user.id && !msg.deleted) {
        if (!websocketService.sendReadReceipt(activeChatId)) {
          chatService.markAsRead(activeChatId).catch(() => {});
        }
      }
    });

    const unsubTyping = websocketService.subscribe(typingTopicKey, `/topic/chat/${activeChatId}/typing`, (evt) => {
      if (evt.userId === user.id) return;
      const timerKey = `${activeChatId}-${evt.userId}`;
      if (typingTimeoutsRef.current[timerKey]) {
        clearTimeout(typingTimeoutsRef.current[timerKey]);
      }

      setTypingByChat((prev) => {
        const currentMap = { ...(prev[activeChatId] || {}) };
        if (evt.typing) {
          currentMap[evt.userId] = evt.username;
        } else {
          delete currentMap[evt.userId];
        }
        return { ...prev, [activeChatId]: currentMap };
      });

      if (evt.typing) {
        typingTimeoutsRef.current[timerKey] = setTimeout(() => {
          setTypingByChat((prev) => {
            const currentMap = { ...(prev[activeChatId] || {}) };
            delete currentMap[evt.userId];
            return { ...prev, [activeChatId]: currentMap };
          });
        }, 4000);
      }
    });

    const unsubReceipts = websocketService.subscribe(
      receiptTopicKey,
      `/topic/chat/${activeChatId}/receipts`,
      (evt) => {
        const readSet = new Set(evt.messageIds || []);
        setMessagesByChat((prev) => {
          const list = prev[activeChatId] || [];
          const updated = list.map((m) => {
            if (!readSet.has(m.id)) return m;
            const nextReceipts = (m.receipts || []).map((r) =>
              r.userId === evt.readerId ? { ...r, status: evt.status, updatedAt: evt.updatedAt } : r
            );
            const allRead = nextReceipts.length > 0 && nextReceipts.every((r) => r.status === 'READ');
            return {
              ...m,
              receipts: nextReceipts,
              overallStatus: allRead ? 'READ' : 'DELIVERED',
            };
          });
          return { ...prev, [activeChatId]: updated };
        });
      }
    );

    return () => {
      unsubChat();
      unsubTyping();
      unsubReceipts();
    };
  }, [activeChatId, user, upsertMessageInState]);

  const markChatRead = useCallback(async (chatId) => {
    setChats((prev) => prev.map((c) => (c.id === chatId ? { ...c, unreadCount: 0 } : c)));
    if (!websocketService.sendReadReceipt(chatId)) {
      try {
        await chatService.markAsRead(chatId);
      } catch {
        // silent fallback
      }
    }
  }, []);

  const selectChat = useCallback(async (chatId) => {
    setActiveChatId(chatId);
    if (!chatId) return;

    await markChatRead(chatId);

    if (!messagesByChat[chatId]) {
      setLoadingMessages(true);
      try {
        const pageData = await chatService.getMessages(chatId, 0, 40);
        setMessagesByChat((prev) => ({ ...prev, [chatId]: pageData.content || [] }));
        setPaginationByChat((prev) => ({
          ...prev,
          [chatId]: { page: pageData.page, hasNext: pageData.hasNext },
        }));
      } catch (err) {
        addToast(extractErrorMessage(err, 'Failed to load message history'));
      } finally {
        setLoadingMessages(false);
      }
    }
  }, [messagesByChat, markChatRead, addToast]);

  const loadOlderMessages = useCallback(async (chatId) => {
    const info = paginationByChat[chatId];
    if (!info || !info.hasNext) return;

    const nextPage = info.page + 1;
    try {
      const pageData = await chatService.getMessages(chatId, nextPage, 40);
      setMessagesByChat((prev) => ({
        ...prev,
        [chatId]: [...(pageData.content || []), ...(prev[chatId] || [])],
      }));
      setPaginationByChat((prev) => ({
        ...prev,
        [chatId]: { page: pageData.page, hasNext: pageData.hasNext },
      }));
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to load older messages'));
    }
  }, [paginationByChat, addToast]);

  const upsertChat = useCallback((chat) => {
    setChats((prev) => {
      const filtered = prev.filter((c) => c.id !== chat.id);
      return [chat, ...filtered];
    });
  }, []);

  const startPrivateChat = useCallback(async (targetUserId) => {
    try {
      const chat = await chatService.createChat({
        chatType: 'PRIVATE',
        participantIds: [targetUserId],
      });
      upsertChat(chat);
      await selectChat(chat.id);
      return chat;
    } catch (err) {
      addToast(extractErrorMessage(err, 'Unable to start conversation'));
      return null;
    }
  }, [upsertChat, selectChat, addToast]);

  const createGroupChat = useCallback(async (chatName, participantIds) => {
    try {
      const chat = await chatService.createChat({
        chatType: 'GROUP',
        chatName,
        participantIds,
      });
      upsertChat(chat);
      await selectChat(chat.id);
      addToast(`Created group "${chat.chatName}"`, 'success');
      return chat;
    } catch (err) {
      addToast(extractErrorMessage(err, 'Unable to create group chat'));
      return null;
    }
  }, [upsertChat, selectChat, addToast]);

  const addGroupParticipants = useCallback(async (chatId, userIds) => {
    try {
      const updated = await chatService.addParticipants(chatId, userIds);
      setChats((prev) => prev.map((c) => (c.id === chatId ? updated : c)));
      addToast('Participants added', 'success');
      return updated;
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to add participants'));
      return null;
    }
  }, [addToast]);

  const sendMessage = useCallback(async (chatId, payload) => {
    const sentOverWs = websocketService.sendMessage({ chatId, ...payload });
    if (!sentOverWs) {
      try {
        const saved = await chatService.sendMessage(chatId, payload);
        upsertMessageInState(chatId, saved);
        updateChatSummary(saved, true, true);
      } catch (err) {
        addToast(extractErrorMessage(err, 'Failed to send message'));
        throw err;
      }
    }
  }, [upsertMessageInState, updateChatSummary, addToast]);

  const editMessage = useCallback(async (messageId, content) => {
    try {
      const updated = await chatService.editMessage(messageId, content);
      upsertMessageInState(updated.chatId, updated);
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to edit message'));
    }
  }, [upsertMessageInState, addToast]);

  const deleteMessage = useCallback(async (messageId) => {
    try {
      const deleted = await chatService.deleteMessage(messageId);
      upsertMessageInState(deleted.chatId, deleted);
    } catch (err) {
      addToast(extractErrorMessage(err, 'Failed to delete message'));
    }
  }, [upsertMessageInState, addToast]);

  const sendTyping = useCallback((chatId, typing) => {
    websocketService.sendTyping(chatId, typing);
  }, []);

  const activeChat = useMemo(
    () => chats.find((c) => c.id === activeChatId) || null,
    [chats, activeChatId]
  );

  const activeMessages = messagesByChat[activeChatId] || [];
  const activeTypingUsers = Object.values(typingByChat[activeChatId] || {});
  const activeHasMore = Boolean(paginationByChat[activeChatId]?.hasNext);

  return (
    <ChatContext.Provider
      value={{
        chats,
        activeChat,
        activeChatId,
        activeMessages,
        activeTypingUsers,
        activeHasMore,
        wsConnected,
        loadingChats,
        loadingMessages,
        toasts,
        dismissToast,
        addToast,
        selectChat,
        loadOlderMessages,
        startPrivateChat,
        createGroupChat,
        addGroupParticipants,
        sendMessage,
        editMessage,
        deleteMessage,
        sendTyping,
      }}
    >
      {children}
    </ChatContext.Provider>
  );
}

export function useChat() {
  const ctx = useContext(ChatContext);
  if (!ctx) {
    throw new Error('useChat must be used within a ChatProvider');
  }
  return ctx;
}
