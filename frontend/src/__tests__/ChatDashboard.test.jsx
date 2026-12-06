import React from 'react';
import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Sidebar } from '../components/Sidebar';
import { ChatWindow } from '../components/ChatWindow';

const mockUseAuth = vi.fn();
const mockUseChat = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

vi.mock('../context/ChatContext', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    useChat: () => mockUseChat(),
  };
});

describe('Chat Dashboard Components', () => {
  const sampleUser = { id: 1, username: 'alice', email: 'alice@connectx.dev' };
  const sampleChat = {
    id: 100,
    chatType: 'PRIVATE',
    chatName: null,
    createdAt: '2026-12-06T10:00:00Z',
    unreadCount: 2,
    participants: [
      { userId: 1, username: 'alice', status: 'ONLINE' },
      { userId: 2, username: 'bob', status: 'ONLINE' },
    ],
    lastMessage: {
      id: 500,
      senderId: 2,
      senderUsername: 'bob',
      content: 'Hey Alice!',
      messageType: 'TEXT',
      createdAt: '2026-12-06T10:05:00Z',
      deleted: false,
    },
  };

  beforeEach(() => {
    vi.clearAllMocks();
    mockUseAuth.mockReturnValue({ user: sampleUser });
  });

  it('renders conversations with unread badge and selects chat on click', async () => {
    const selectChatMock = vi.fn();
    mockUseChat.mockReturnValue({
      chats: [sampleChat],
      activeChatId: null,
      selectChat: selectChatMock,
      startPrivateChat: vi.fn(),
      loadingChats: false,
    });

    const user = userEvent.setup();
    render(<Sidebar onOpenCreateGroup={vi.fn()} />);

    expect(screen.getByText('bob')).toBeInTheDocument();
    expect(screen.getByText('Hey Alice!')).toBeInTheDocument();
    expect(screen.getByLabelText('2 unread messages')).toHaveTextContent('2');

    await user.click(screen.getByText('bob'));
    expect(selectChatMock).toHaveBeenCalledWith(100);
  });

  it('renders messages and sends a new message from ChatWindow', async () => {
    const sendMessageMock = vi.fn().mockResolvedValue(undefined);
    const sendTypingMock = vi.fn();

    mockUseChat.mockReturnValue({
      activeChat: sampleChat,
      activeMessages: [
        {
          id: 500,
          chatId: 100,
          senderId: 2,
          senderUsername: 'bob',
          content: 'Hey Alice!',
          messageType: 'TEXT',
          createdAt: '2026-12-06T10:05:00Z',
          deleted: false,
          overallStatus: 'READ',
        },
        {
          id: 501,
          chatId: 100,
          senderId: 1,
          senderUsername: 'alice',
          content: null,
          messageType: 'TEXT',
          createdAt: '2026-12-06T10:06:00Z',
          deleted: true,
          overallStatus: 'DELIVERED',
        },
      ],
      activeTypingUsers: ['bob'],
      activeHasMore: false,
      loadingMessages: false,
      selectChat: vi.fn(),
      loadOlderMessages: vi.fn(),
      sendMessage: sendMessageMock,
      editMessage: vi.fn(),
      deleteMessage: vi.fn(),
      sendTyping: sendTypingMock,
      addGroupParticipants: vi.fn(),
      addToast: vi.fn(),
    });

    const user = userEvent.setup();
    render(<ChatWindow />);

    expect(screen.getByText('Hey Alice!')).toBeInTheDocument();
    expect(screen.getByText('This message was deleted')).toBeInTheDocument();
    expect(screen.getByText('bob is typing...')).toBeInTheDocument();

    const input = screen.getByLabelText('Message input');
    await user.type(input, 'Hello Bob!');
    await user.click(screen.getByRole('button', { name: /send message/i }));

    await waitFor(() => {
      expect(sendMessageMock).toHaveBeenCalledWith(100, {
        content: 'Hello Bob!',
        messageType: 'TEXT',
        attachmentUrl: null,
        attachmentName: null,
        attachmentSize: null,
      });
      expect(input).toHaveValue('');
    });
  });
});
