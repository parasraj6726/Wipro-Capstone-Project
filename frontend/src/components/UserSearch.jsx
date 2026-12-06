import React, { useEffect, useState } from 'react';
import { Search, X, MessageCircle } from 'lucide-react';
import { userService } from '../services/userService';
import { useDebounce } from '../hooks/useDebounce';
import { Avatar } from './Avatar';

export function UserSearch({ onSelectUser }) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const [searching, setSearching] = useState(false);
  const [open, setOpen] = useState(false);

  const debouncedQuery = useDebounce(query, 250);

  useEffect(() => {
    let active = true;
    async function runSearch() {
      if (!debouncedQuery.trim()) {
        setResults([]);
        setOpen(false);
        return;
      }
      setSearching(true);
      try {
        const users = await userService.searchUsers(debouncedQuery.trim());
        if (active) {
          setResults(users);
          setOpen(true);
        }
      } catch {
        if (active) setResults([]);
      } finally {
        if (active) setSearching(false);
      }
    }
    runSearch();
    return () => {
      active = false;
    };
  }, [debouncedQuery]);

  const handlePick = async (userId) => {
    setQuery('');
    setResults([]);
    setOpen(false);
    await onSelectUser(userId);
  };

  return (
    <div style={{ position: 'relative' }}>
      <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
        <Search
          size={16}
          style={{ position: 'absolute', left: '0.75rem', color: 'var(--text-muted)', pointerEvents: 'none' }}
        />
        <input
          type="text"
          className="input-field"
          style={{ paddingLeft: '2.25rem', paddingRight: query ? '2.25rem' : '0.85rem', paddingTop: '0.55rem', paddingBottom: '0.55rem' }}
          placeholder="Search people by name or email..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          aria-label="Search users"
        />
        {query && (
          <button
            type="button"
            className="btn-ghost"
            onClick={() => {
              setQuery('');
              setOpen(false);
            }}
            style={{ position: 'absolute', right: '0.35rem' }}
            aria-label="Clear search"
          >
            <X size={15} />
          </button>
        )}
      </div>

      {open && (
        <div
          style={{
            position: 'absolute',
            top: 'calc(100% + 6px)',
            left: 0,
            right: 0,
            backgroundColor: 'var(--bg-modal)',
            border: '1px solid var(--border-strong)',
            borderRadius: '12px',
            boxShadow: 'var(--shadow-lg)',
            zIndex: 50,
            maxHeight: 260,
            overflowY: 'auto',
            padding: '0.35rem',
          }}
        >
          {searching ? (
            <div style={{ padding: '0.75rem', fontSize: '0.85rem', color: 'var(--text-secondary)' }}>
              Searching users...
            </div>
          ) : results.length === 0 ? (
            <div style={{ padding: '0.75rem', fontSize: '0.85rem', color: 'var(--text-secondary)' }}>
              No matching users found
            </div>
          ) : (
            results.map((u) => (
              <button
                key={u.id}
                type="button"
                className="chat-item"
                onClick={() => handlePick(u.id)}
              >
                <Avatar name={u.username} src={u.profilePicture} size={34} showStatus status={u.status} />
                <div className="chat-item-body">
                  <div className="chat-item-title">{u.username}</div>
                  <div className="chat-item-preview">{u.email}</div>
                </div>
                <MessageCircle size={16} style={{ color: 'var(--accent-primary)' }} />
              </button>
            ))
          )}
        </div>
      )}
    </div>
  );
}

export default UserSearch;
