import React, { useEffect, useState } from 'react';
import { Users, X } from 'lucide-react';
import { userService } from '../services/userService';
import { Avatar } from './Avatar';

export function CreateGroupModal({
  isOpen,
  onClose,
  onSubmit,
  mode = 'create',
  excludeUserIds = [],
  title = 'Create Group Conversation',
}) {
  const [groupName, setGroupName] = useState('');
  const [users, setUsers] = useState([]);
  const [selectedIds, setSelectedIds] = useState([]);
  const [filter, setFilter] = useState('');
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!isOpen) return;
    setGroupName('');
    setSelectedIds([]);
    setFilter('');
    setError('');
    setLoading(true);
    userService
      .getAllUsers()
      .then((list) => {
        const excluded = new Set(excludeUserIds);
        setUsers(list.filter((u) => !excluded.has(u.id)));
      })
      .catch(() => setUsers([]))
      .finally(() => setLoading(false));
  }, [isOpen, excludeUserIds]);

  if (!isOpen) return null;

  const toggleUser = (id) => {
    setSelectedIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const filteredUsers = users.filter((u) =>
    `${u.username} ${u.email}`.toLowerCase().includes(filter.trim().toLowerCase())
  );

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (mode === 'create' && !groupName.trim()) {
      return setError('Group name is required');
    }
    if (selectedIds.length === 0) {
      return setError('Select at least one participant');
    }

    setSubmitting(true);
    try {
      await onSubmit(groupName.trim(), selectedIds);
      onClose();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label={title}>
      <div className="modal-card">
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1rem' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', fontWeight: 700, fontSize: '1.08rem' }}>
            <Users size={19} style={{ color: 'var(--accent-primary)' }} />
            <span>{title}</span>
          </div>
          <button type="button" className="btn-ghost" onClick={onClose} aria-label="Close modal">
            <X size={18} />
          </button>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          {mode === 'create' && (
            <div className="form-group">
              <label htmlFor="group-name">Group Name</label>
              <input
                id="group-name"
                type="text"
                className="input-field"
                placeholder="e.g. Engineering Team"
                value={groupName}
                onChange={(e) => setGroupName(e.target.value)}
              />
            </div>
          )}

          <div className="form-group">
            <label htmlFor="group-filter">Select Participants ({selectedIds.length} selected)</label>
            <input
              id="group-filter"
              type="text"
              className="input-field"
              placeholder="Filter users..."
              value={filter}
              onChange={(e) => setFilter(e.target.value)}
              style={{ marginBottom: '0.6rem' }}
            />
            <div
              style={{
                maxHeight: 220,
                overflowY: 'auto',
                border: '1px solid var(--border-subtle)',
                borderRadius: '10px',
                padding: '0.3rem',
              }}
            >
              {loading ? (
                <div style={{ padding: '0.75rem', fontSize: '0.85rem', color: 'var(--text-secondary)' }}>
                  Loading users...
                </div>
              ) : filteredUsers.length === 0 ? (
                <div style={{ padding: '0.75rem', fontSize: '0.85rem', color: 'var(--text-secondary)' }}>
                  No available users
                </div>
              ) : (
                filteredUsers.map((u) => {
                  const checked = selectedIds.includes(u.id);
                  return (
                    <label
                      key={u.id}
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: '0.65rem',
                        padding: '0.5rem 0.6rem',
                        borderRadius: '8px',
                        cursor: 'pointer',
                        backgroundColor: checked ? 'var(--accent-soft)' : 'transparent',
                      }}
                    >
                      <input
                        type="checkbox"
                        checked={checked}
                        onChange={() => toggleUser(u.id)}
                      />
                      <Avatar name={u.username} src={u.profilePicture} size={30} showStatus status={u.status} />
                      <div style={{ minWidth: 0 }}>
                        <div style={{ fontSize: '0.88rem', fontWeight: 600 }}>{u.username}</div>
                        <div style={{ fontSize: '0.76rem', color: 'var(--text-secondary)' }}>{u.email}</div>
                      </div>
                    </label>
                  );
                })
              )}
            </div>
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.6rem' }}>
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Saving...' : mode === 'create' ? 'Create Group' : 'Add Members'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default CreateGroupModal;
