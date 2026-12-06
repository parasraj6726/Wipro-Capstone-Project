import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const WS_URL = import.meta.env.VITE_WS_URL || '/ws';

class WebSocketService {
  constructor() {
    this.client = null;
    this.connected = false;
    this.subscriptions = new Map();
    this.connectionListeners = new Set();
  }

  connect(token) {
    if (!token) return;
    if (this.client && this.client.active) {
      return;
    }

    this.client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
      reconnectDelay: 3000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        this.connected = true;
        this.resubscribeAll();
        this.notifyConnection(true);
      },
      onDisconnect: () => {
        this.connected = false;
        this.notifyConnection(false);
      },
      onWebSocketClose: () => {
        this.connected = false;
        this.notifyConnection(false);
      },
      onStompError: (frame) => {
        console.error('STOMP error:', frame.headers?.message || frame.body);
      },
    });

    this.client.activate();
  }

  disconnect() {
    this.subscriptions.forEach((entry) => {
      if (entry.stompSub) {
        try {
          entry.stompSub.unsubscribe();
        } catch {
          // ignore cleanup errors
        }
      }
    });
    this.subscriptions.clear();
    this.connected = false;

    if (this.client) {
      this.client.deactivate();
      this.client = null;
    }
    this.notifyConnection(false);
  }

  subscribe(key, destination, callback) {
    if (this.subscriptions.has(key)) {
      this.unsubscribe(key);
    }
    const entry = { destination, callback, stompSub: null };
    if (this.client && this.connected) {
      entry.stompSub = this.client.subscribe(destination, (frame) => {
        try {
          callback(JSON.parse(frame.body));
        } catch {
          callback(frame.body);
        }
      });
    }
    this.subscriptions.set(key, entry);
    return () => this.unsubscribe(key);
  }

  unsubscribe(key) {
    const entry = this.subscriptions.get(key);
    if (entry?.stompSub) {
      try {
        entry.stompSub.unsubscribe();
      } catch {
        // ignore unsubscribe errors
      }
    }
    this.subscriptions.delete(key);
  }

  resubscribeAll() {
    if (!this.client || !this.connected) return;
    this.subscriptions.forEach((entry) => {
      if (entry.stompSub) {
        try {
          entry.stompSub.unsubscribe();
        } catch {
          // ignore
        }
      }
      entry.stompSub = this.client.subscribe(entry.destination, (frame) => {
        try {
          entry.callback(JSON.parse(frame.body));
        } catch {
          entry.callback(frame.body);
        }
      });
    });
  }

  publish(destination, body) {
    if (!this.client || !this.connected) {
      return false;
    }
    this.client.publish({
      destination,
      body: JSON.stringify(body),
    });
    return true;
  }

  sendMessage(payload) {
    return this.publish('/app/chat.send', payload);
  }

  sendTyping(chatId, typing) {
    return this.publish('/app/chat.typing', { chatId, typing });
  }

  sendReadReceipt(chatId) {
    return this.publish('/app/chat.read', { chatId });
  }

  onConnectionChange(listener) {
    this.connectionListeners.add(listener);
    listener(this.connected);
    return () => this.connectionListeners.delete(listener);
  }

  notifyConnection(isConnected) {
    this.connectionListeners.forEach((listener) => listener(isConnected));
  }
}

export const websocketService = new WebSocketService();
