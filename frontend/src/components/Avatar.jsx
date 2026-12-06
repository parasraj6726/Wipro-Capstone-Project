import React from 'react';
import { getAvatarColor, getInitials } from '../utils/dateUtils';

export function Avatar({ name, src, size = 40, showStatus = false, status = 'OFFLINE' }) {
  const isOnline = status === 'ONLINE';
  const style = {
    width: `${size}px`,
    height: `${size}px`,
    fontSize: `${Math.max(12, Math.floor(size * 0.38))}px`,
    backgroundColor: getAvatarColor(name || 'ConnectX'),
  };

  return (
    <span className="avatar" style={style} title={name}>
      {src ? <img src={src} alt={name || 'Avatar'} /> : getInitials(name)}
      {showStatus && (
        <span
          className={`presence-dot ${isOnline ? 'online' : 'offline'}`}
          aria-label={isOnline ? 'Online' : 'Offline'}
        />
      )}
    </span>
  );
}

export default Avatar;
