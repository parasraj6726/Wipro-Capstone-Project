import React from 'react';
import { Navbar } from '../components/Navbar';

export function Dashboard() {
  return (
    <div className="app-shell">
      <Navbar />
      <div className="empty-state">
        <h2>ConnectX Chat Workspace</h2>
        <p>Dashboard UI will be wired in Phase 6.</p>
      </div>
    </div>
  );
}

export default Dashboard;
