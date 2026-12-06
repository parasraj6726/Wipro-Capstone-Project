import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { LogOut, MessageSquare, Moon, Sun, User as UserIcon } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { Avatar } from './Avatar';

export function Navbar({ wsConnected }) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <header className="top-navbar">
      <Link to="/" className="navbar-brand" style={{ textDecoration: 'none' }}>
        <span className="navbar-brand-icon">
          <MessageSquare size={18} />
        </span>
        <span>ConnectX</span>
        {typeof wsConnected === 'boolean' && (
          <span
            title={wsConnected ? 'Real-time connected' : 'Reconnecting...'}
            style={{
              fontSize: '0.72rem',
              padding: '0.18rem 0.5rem',
              borderRadius: '999px',
              backgroundColor: wsConnected ? 'var(--status-success-soft)' : 'var(--status-danger-soft)',
              color: wsConnected ? 'var(--status-success)' : 'var(--status-danger)',
              fontWeight: 600,
            }}
          >
            {wsConnected ? 'Live' : 'Connecting'}
          </span>
        )}
      </Link>

      <div className="navbar-actions">
        <button
          type="button"
          className="btn-ghost"
          onClick={toggleTheme}
          title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
          aria-label="Toggle color theme"
        >
          {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
        </button>

        {user && (
          <>
            <Link
              to="/profile"
              className="btn-ghost"
              style={{ display: 'inline-flex', alignItems: 'center', gap: '0.45rem', padding: '0.3rem 0.6rem' }}
              title="Profile Settings"
            >
              <Avatar
                name={user.username}
                src={user.profilePicture}
                size={28}
                showStatus
                status="ONLINE"
              />
              <span style={{ fontSize: '0.88rem', fontWeight: 600, color: 'var(--text-primary)' }}>
                {user.username}
              </span>
              <UserIcon size={15} />
            </Link>
            <button
              type="button"
              className="btn-ghost"
              onClick={handleLogout}
              title="Sign out"
              aria-label="Sign out"
            >
              <LogOut size={18} />
            </button>
          </>
        )}
      </div>
    </header>
  );
}

export default Navbar;
