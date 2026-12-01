import React from 'react';
import { Link, Outlet, useLocation } from 'react-router-dom';
import { LogOut, Store } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';

export const DeliveryLayout: React.FC = () => {
  const { user, logout } = useAuth();
  const location = useLocation();

  const links = [
    { to: '/delivery/dashboard', label: 'Dashboard' },
    { to: '/delivery/active', label: 'Active' },
    { to: '/delivery/history', label: 'History' },
    { to: '/delivery/profile', label: 'Profile' },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-background pb-16 text-text-primary">
      <header className="bg-secondary text-white border-b border-primary/20 px-4 py-3 flex justify-between items-center">
        <div className="flex items-center gap-2.5">
          <img src="/dalchini-logo.png" alt="Dalchini" className="h-9 w-9 rounded-full object-cover border border-primary/40" />
          <div className="leading-tight">
            <span className="block font-display font-bold tracking-wider text-primary-light">DALCHINI</span>
            <span className="block font-tagline italic text-xs text-gray-300">Delivery Partner • {user?.firstName}</span>
          </div>
        </div>
        <div className="flex items-center gap-4 text-xs">
          <Link to="/" className="flex items-center gap-1 text-gray-300 hover:text-primary-light">
            <Store className="w-4 h-4" /> Store
          </Link>
          <button onClick={logout} className="flex items-center gap-1 text-red-300 hover:text-red-200">
            <LogOut className="w-4 h-4" /> Logout
          </button>
        </div>
      </header>
      <main className="flex-1 p-4 md:p-6 max-w-4xl w-full mx-auto">
        <Outlet />
      </main>
      <nav className="fixed bottom-0 w-full bg-surface border-t border-border flex justify-around p-3 text-xs font-medium shadow-lg">
        {links.map((item) => (
          <Link
            key={item.to}
            to={item.to}
            className={`px-3 py-1 rounded-md ${
              location.pathname === item.to ? 'text-primary-dark font-bold bg-surface-warm' : 'text-text-secondary'
            }`}
          >
            {item.label}
          </Link>
        ))}
      </nav>
    </div>
  );
};
