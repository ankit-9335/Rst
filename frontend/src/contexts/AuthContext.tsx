import React, { createContext, useState, useEffect } from 'react';
import toast from 'react-hot-toast';
import type { User } from '../types';
import api from '../lib/axios';

interface AuthContextType {
  user: User | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (data: any) => Promise<User | void>;
  register: (data: any) => Promise<User | void>;
  logout: () => void;
}

export const AuthContext = createContext<AuthContextType | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (token) {
      api.get('/auth/me').then(res => {
        setUser(res.data.data);
      }).catch(() => {
        localStorage.removeItem('token');
      }).finally(() => {
        setIsLoading(false);
      });
    } else {
      setIsLoading(false);
    }
  }, []);

  const login = async (data: any): Promise<User> => {
    try {
      const res = await api.post('/auth/login', data);
      localStorage.setItem('token', res.data.data.accessToken);
      setUser(res.data.data.user);
      toast.success(`Welcome back, ${res.data.data.user.firstName}!`);
      return res.data.data.user;
    } catch (err: any) {
      const message = err?.response?.data?.message || 'Invalid email or password';
      toast.error(message);
      throw err;
    }
  };

  const register = async (data: any): Promise<User> => {
    try {
      const res = await api.post('/auth/register', data);
      localStorage.setItem('token', res.data.data.accessToken);
      setUser(res.data.data.user);
      toast.success('Account created successfully!');
      return res.data.data.user;
    } catch (err: any) {
      const message = err?.response?.data?.message || 'Registration failed';
      toast.error(message);
      throw err;
    }
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } finally {
      localStorage.removeItem('token');
      setUser(null);
      toast.success('Logged out');
    }
  };

  return (
    <AuthContext.Provider value={{ user, isAuthenticated: !!user, isLoading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
};
