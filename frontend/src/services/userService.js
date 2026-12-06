import api from './api';

export const userService = {
  async getAllUsers() {
    const { data } = await api.get('/users');
    return data;
  },

  async searchUsers(query = '') {
    const { data } = await api.get('/users/search', { params: { query } });
    return data;
  },

  async getUserById(id) {
    const { data } = await api.get(`/users/${id}`);
    return data;
  },

  async updateProfile(payload) {
    const { data } = await api.put('/users/profile', payload);
    return data;
  },
};
