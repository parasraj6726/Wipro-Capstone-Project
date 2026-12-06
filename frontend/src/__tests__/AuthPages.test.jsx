import React from 'react';
import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { Login } from '../pages/Login';
import { Register } from '../pages/Register';
import { ThemeProvider } from '../context/ThemeContext';
import { authService } from '../services/authService';

const mockUseAuth = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

describe('Auth Pages', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('validates login inputs and displays API error on failed login', async () => {
    const loginMock = vi.fn().mockRejectedValue({
      response: { data: { message: 'Invalid email or password' } },
    });
    mockUseAuth.mockReturnValue({
      isAuthenticated: false,
      login: loginMock,
    });

    const user = userEvent.setup();
    render(
      <ThemeProvider>
        <MemoryRouter>
          <Login />
        </MemoryRouter>
      </ThemeProvider>
    );

    await user.click(screen.getByRole('button', { name: /sign in/i }));
    expect(screen.getByRole('alert')).toHaveTextContent('Email is required');

    await user.type(screen.getByLabelText(/email/i), 'alice@connectx.dev');
    await user.type(screen.getByLabelText(/password/i), 'wrongpass');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(loginMock).toHaveBeenCalledWith({
        email: 'alice@connectx.dev',
        password: 'wrongpass',
      });
      expect(screen.getByRole('alert')).toHaveTextContent('Invalid email or password');
    });
  });

  it('validates password confirmation and submits registration', async () => {
    const registerMock = vi.fn().mockResolvedValue({ id: 1, username: 'alice' });
    mockUseAuth.mockReturnValue({
      isAuthenticated: false,
      register: registerMock,
    });

    const user = userEvent.setup();
    render(
      <ThemeProvider>
        <MemoryRouter>
          <Register />
        </MemoryRouter>
      </ThemeProvider>
    );

    await user.type(screen.getByLabelText(/username/i), 'alice');
    await user.type(screen.getByLabelText(/^email$/i), 'alice@connectx.dev');
    await user.type(screen.getByLabelText(/^password$/i), 'secret123');
    await user.type(screen.getByLabelText(/confirm password/i), 'mismatch');
    await user.click(screen.getByRole('button', { name: /create account/i }));

    expect(screen.getByRole('alert')).toHaveTextContent('Passwords do not match');
    expect(registerMock).not.toHaveBeenCalled();

    await user.clear(screen.getByLabelText(/confirm password/i));
    await user.type(screen.getByLabelText(/confirm password/i), 'secret123');
    await user.click(screen.getByRole('button', { name: /create account/i }));

    await waitFor(() => {
      expect(registerMock).toHaveBeenCalledWith({
        username: 'alice',
        email: 'alice@connectx.dev',
        password: 'secret123',
        confirmPassword: 'secret123',
      });
    });
  });

  it('exposes authService methods cleanly', () => {
    expect(typeof authService.login).toBe('function');
    expect(typeof authService.register).toBe('function');
    expect(typeof authService.getMe).toBe('function');
  });
});
