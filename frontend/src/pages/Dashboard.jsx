import React, { useState } from 'react';
import { ChatProvider, useChat } from '../context/ChatContext';
import { Navbar } from '../components/Navbar';
import { Sidebar } from '../components/Sidebar';
import { ChatWindow } from '../components/ChatWindow';
import { CreateGroupModal } from '../components/CreateGroupModal';
import { Toast } from '../components/Toast';

function DashboardContent() {
  const { activeChatId, wsConnected, toasts, dismissToast, createGroupChat } = useChat();
  const [createGroupOpen, setCreateGroupOpen] = useState(false);

  return (
    <div className="app-shell">
      <Navbar wsConnected={wsConnected} />

      <main className={`dashboard-layout ${activeChatId ? 'has-active-chat' : ''}`}>
        <Sidebar onOpenCreateGroup={() => setCreateGroupOpen(true)} />
        <ChatWindow />
      </main>

      <CreateGroupModal
        isOpen={createGroupOpen}
        onClose={() => setCreateGroupOpen(false)}
        mode="create"
        onSubmit={createGroupChat}
      />

      <Toast toasts={toasts} onDismiss={dismissToast} />
    </div>
  );
}

export function Dashboard() {
  return (
    <ChatProvider>
      <DashboardContent />
    </ChatProvider>
  );
}

export default Dashboard;
