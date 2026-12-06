import api from './api';

export const chatService = {
  async getChats() {
    const { data } = await api.get('/chats');
    return data;
  },

  async createChat(payload) {
    const { data } = await api.post('/chats', payload);
    return data;
  },

  async getChatById(chatId) {
    const { data } = await api.get(`/chats/${chatId}`);
    return data;
  },

  async addParticipants(chatId, userIds) {
    const { data } = await api.post(`/chats/${chatId}/participants`, { userIds });
    return data;
  },

  async getMessages(chatId, page = 0, size = 40) {
    const { data } = await api.get(`/chats/${chatId}/messages`, { params: { page, size } });
    return data;
  },

  async sendMessage(chatId, payload) {
    const { data } = await api.post(`/chats/${chatId}/messages`, payload);
    return data;
  },

  async editMessage(messageId, content) {
    const { data } = await api.put(`/messages/${messageId}`, { content });
    return data;
  },

  async deleteMessage(messageId) {
    const { data } = await api.delete(`/messages/${messageId}`);
    return data;
  },

  async markAsRead(chatId) {
    const { data } = await api.post(`/chats/${chatId}/read`);
    return data;
  },

  async uploadFile(file) {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await api.post('/files/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },
};
