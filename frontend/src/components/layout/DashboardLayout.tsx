import React, { useState } from 'react';
import { Link, Outlet, useLocation } from 'react-router-dom';
import { LogOut, Store, Menu, X } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';

interface DashboardLayoutProps {
  navItems: { label: string; href: string }[];
}

export const DashboardLayout: React.FC<DashboardLayoutProps> = ({ navItems }) => {
  const { user, logout } = useAuth();
  const location = useLocation();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  return (
    <div className="min-h-screen flex bg-background text-text-primary">
      <aside className="w-64 bg-secondary text-gray-200 hidden md:flex flex-col border-r border-primary/20">
        <div className="p-5 border-b border-white/10 flex items-center gap-3">
          <img src="/dalchini-logo.jpg" alt="Dalchini" className="h-10 w-10 rounded-full object-cover border border-primary/50" />
          <div className="leading-tight">
            <h2 className="font-display text-lg font-bold tracking-wider text-primary-light">DALCHINI</h2>
            <p className="font-tagline italic text-xs text-gray-300">The Taste of India</p>
          </div>
        </div>
        <nav className="p-4 space-y-1.5 flex-1">
          {navItems.map((item) => {
            const active = location.pathname === item.href;
            return (
              <Link
                key={item.href}
                to={item.href}
                className={`block px-4 py-2.5 rounded-lg text-sm font-medium transition-colors ${
                  active
                    ? 'bg-primary text-secondary font-semibold shadow-sm'
                    : 'text-gray-300 hover:bg-white/10 hover:text-white'
                }`}
              >
                {item.label}
              </Link>
            );
          })}
        </nav>
        <div className="p-4 border-t border-white/10 space-y-2 text-xs">
          <Link to="/" className="flex items-center gap-2 text-gray-300 hover:text-primary-light py-1">
            <Store className="w-4 h-4" />
            <span>Back to Storefront</span>
          </Link>
          <button onClick={logout} className="flex items-center gap-2 text-red-300 hover:text-red-200 py-1 w-full text-left">
            <LogOut className="w-4 h-4" />
            <span>Logout</span>
          </button>
        </div>
      </aside>
      <div className="flex-1 flex flex-col min-w-0">
        <header className="bg-surface border-b border-border px-4 md:px-6 py-3.5 flex justify-between items-center">
          <div className="md:hidden flex items-center gap-2">
            <button
              type="button"
              aria-label="Toggle dashboard navigation"
              onClick={() => setMobileMenuOpen((prev) => !prev)}
              className="p-1.5 rounded-lg border border-border text-text-primary hover:bg-surface-warm"
            >
              {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
            </button>
            <img src="/dalchini-logo.jpg" alt="Dalchini" className="h-8 w-8 rounded-full object-cover" />
            <span className="font-display font-bold text-secondary">DALCHINI</span>
          </div>
          <div className="ml-auto flex items-center gap-4 text-sm">
            <span className="px-2.5 py-1 rounded-full bg-surface-warm border border-border text-xs font-semibold text-accent">
              {user?.role}
            </span>
            <span className="text-text-secondary hidden sm:inline">{user?.email}</span>
            <button onClick={logout} className="md:hidden text-danger text-xs font-semibold">Logout</button>
          </div>
        </header>

        {/* Mobile Navigation Drawer */}
        {mobileMenuOpen && (
          <nav className="md:hidden bg-secondary text-gray-200 px-4 py-3 space-y-1 border-b border-primary/20">
            {navItems.map((item) => {
              const active = location.pathname === item.href;
              return (
                <Link
                  key={item.href}
                  to={item.href}
                  onClick={() => setMobileMenuOpen(false)}
                  className={`block px-3 py-2 rounded-lg text-sm font-medium ${
                    active ? 'bg-primary text-secondary font-semibold' : 'text-gray-200 hover:bg-white/10'
                  }`}
                >
                  {item.label}
                </Link>
              );
            })}
            <Link
              to="/"
              onClick={() => setMobileMenuOpen(false)}
              className="flex items-center gap-2 px-3 py-2 text-xs text-gray-300 hover:text-primary-light"
            >
              <Store className="w-4 h-4" /> Back to Storefront
            </Link>
          </nav>
        )}

        <main className="flex-1 p-4 md:p-6 overflow-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
