import React from 'react';
import { formatLastSeen } from '../utils/dateUtils';

export function OnlineStatus({ status, lastSeen, showText = true }) {
  const isOnline = status === 'ONLINE';

  return (
    <span
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        gap: '0.4rem',
        fontSize: '0.8rem',
        color: isOnline ? 'var(--status-online)' : 'var(--text-secondary)',
      }}
    >
      <span
        style={{
          width: 8,
          height: 8,
          borderRadius: '50%',
          backgroundColor: isOnline ? 'var(--status-online)' : 'var(--status-offline)',
          display: 'inline-block',
        }}
      />
      {showText && <span>{isOnline ? 'Online' : formatLastSeen(lastSeen)}</span>}
    </span>
  );
}

export default OnlineStatus;
