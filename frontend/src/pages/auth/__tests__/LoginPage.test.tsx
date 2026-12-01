import { describe, it, expect, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { LoginPage } from '../LoginPage';
import { AuthContext } from '../../../contexts/AuthContext';

describe('LoginPage', () => {
  it('renders login form and submits valid credentials', async () => {
    const user = userEvent.setup();
    const mockLogin = vi.fn().mockResolvedValue(undefined);

    render(
      <MemoryRouter>
        <AuthContext.Provider
          value={{
            user: null,
            isAuthenticated: false,
            isLoading: false,
            login: mockLogin,
            register: vi.fn(),
            logout: vi.fn(),
          }}
        >
          <LoginPage />
        </AuthContext.Provider>
      </MemoryRouter>
    );

    const inputs = screen.getAllByRole('textbox');
    await user.type(inputs[0], 'customer@dalchini.in');
    const passwordInput = document.querySelector('input[type="password"]') as HTMLInputElement;
    await user.type(passwordInput, 'StrongPass123@');

    await user.click(screen.getByRole('button', { name: /login/i }));

    await waitFor(() => {
      expect(mockLogin).toHaveBeenCalledWith({
        email: 'customer@dalchini.in',
        password: 'StrongPass123@',
      });
    });
  });

  it('prevents submission on invalid email', async () => {
    const user = userEvent.setup();
    const mockLogin = vi.fn();

    render(
      <MemoryRouter>
        <AuthContext.Provider
          value={{
            user: null,
            isAuthenticated: false,
            isLoading: false,
            login: mockLogin,
            register: vi.fn(),
            logout: vi.fn(),
          }}
        >
          <LoginPage />
        </AuthContext.Provider>
      </MemoryRouter>
    );

    const inputs = screen.getAllByRole('textbox');
    await user.type(inputs[0], 'invalid-email');
    await user.click(screen.getByRole('button', { name: /login/i }));

    await waitFor(() => {
      expect(mockLogin).not.toHaveBeenCalled();
    });
  });
});
