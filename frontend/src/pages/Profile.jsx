import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Camera, CheckCircle, AlertCircle, Save } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { Navbar } from '../components/Navbar';
import { Avatar } from '../components/Avatar';
import { userService } from '../services/userService';
import { chatService } from '../services/chatService';
import { extractErrorMessage } from '../services/api';
import { validateUsername } from '../utils/validators';

export function Profile() {
  const { user, updateUser } = useAuth();
  const [username, setUsername] = useState(user?.username || '');
  const [bio, setBio] = useState(user?.bio || '');
  const [profilePicture, setProfilePicture] = useState(user?.profilePicture || '');
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const handleAvatarUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setError('');
    setUploading(true);
    try {
      const uploaded = await chatService.uploadFile(file);
      setProfilePicture(uploaded.url);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to upload profile picture'));
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    const usernameError = validateUsername(username);
    if (usernameError) return setError(usernameError);

    setSaving(true);
    try {
      const updated = await userService.updateProfile({
        username: username.trim(),
        bio: bio.trim(),
        profilePicture: profilePicture.trim(),
      });
      updateUser(updated);
      setSuccess('Profile updated successfully');
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to update profile'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="app-shell">
      <Navbar />
      <div style={{ flex: 1, overflowY: 'auto', padding: '2rem 1rem' }}>
        <div className="auth-card" style={{ maxWidth: 540, margin: '0 auto' }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1.5rem' }}>
            <Link to="/" className="btn btn-secondary" style={{ padding: '0.45rem 0.85rem' }}>
              <ArrowLeft size={16} />
              <span>Back to Chats</span>
            </Link>
            <h2 style={{ margin: 0, fontSize: '1.2rem' }}>Profile Settings</h2>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: '1.1rem', marginBottom: '1.5rem' }}>
            <Avatar name={username || user?.username} src={profilePicture} size={72} showStatus status="ONLINE" />
            <div>
              <div style={{ fontWeight: 700, fontSize: '1.05rem' }}>{user?.username}</div>
              <div style={{ color: 'var(--text-secondary)', fontSize: '0.88rem', marginBottom: '0.5rem' }}>
                {user?.email}
              </div>
              <label className="btn btn-secondary" style={{ padding: '0.4rem 0.8rem', fontSize: '0.82rem' }}>
                <Camera size={15} />
                <span>{uploading ? 'Uploading...' : 'Upload Avatar'}</span>
                <input
                  type="file"
                  accept="image/*"
                  onChange={handleAvatarUpload}
                  style={{ display: 'none' }}
                  disabled={uploading}
                />
              </label>
            </div>
          </div>

          {error && (
            <div className="alert alert-error" role="alert">
              <AlertCircle size={17} />
              <span>{error}</span>
            </div>
          )}

          {success && (
            <div className="alert alert-success" role="status">
              <CheckCircle size={17} />
              <span>{success}</span>
            </div>
          )}

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label htmlFor="profile-username">Username</label>
              <input
                id="profile-username"
                type="text"
                className="input-field"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="profile-bio">Bio</label>
              <textarea
                id="profile-bio"
                className="input-field"
                rows={3}
                maxLength={255}
                placeholder="Tell others a little about yourself..."
                value={bio}
                onChange={(e) => setBio(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="profile-pic">Profile Picture URL (optional)</label>
              <input
                id="profile-pic"
                type="text"
                className="input-field"
                placeholder="/uploads/... or https://..."
                value={profilePicture}
                onChange={(e) => setProfilePicture(e.target.value)}
              />
            </div>

            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={saving}>
              <Save size={17} />
              <span>{saving ? 'Saving...' : 'Save Changes'}</span>
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

export default Profile;
