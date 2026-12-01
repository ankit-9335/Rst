import React from 'react';
import { Link, Outlet } from 'react-router-dom';
import { ShoppingBag, LayoutDashboard } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { useCart } from '../../hooks/useCart';
import { Role } from '../../types';

export const CustomerLayout: React.FC = () => {
  const { isAuthenticated, user, logout } = useAuth();
  const { itemCount } = useCart();

  const dashboardHref =
    user?.role === Role.ADMIN
      ? '/admin/dashboard'
      : user?.role === Role.OWNER
        ? '/owner/dashboard'
        : user?.role === Role.DELIVERY_PARTNER
          ? '/delivery/dashboard'
          : null;

  return (
    <div className="min-h-screen flex flex-col bg-background text-text-primary">
      <header className="sticky top-0 z-40 border-b border-border bg-surface/95 backdrop-blur py-3 shadow-sm">
        <div className="container mx-auto px-4 flex items-center justify-between">
          <Link to="/" className="flex items-center gap-3 group">
            <img
              src="/dalchini-logo.jpg"
              alt="Dalchini Logo"
              className="h-11 w-11 rounded-full object-cover border border-primary/40 shadow-sm"
            />
            <div className="leading-tight">
              <span className="block font-display text-xl font-extrabold tracking-wider text-secondary group-hover:text-primary-dark transition-colors">
                DALCHINI
              </span>
              <span className="block font-tagline italic text-sm font-semibold text-primary-dark -mt-0.5">
                The Taste of India
              </span>
            </div>
          </Link>

          <nav className="flex items-center space-x-5 text-sm font-medium">
            <Link to="/menu" className="text-text-primary hover:text-primary-dark transition-colors">Menu</Link>
            <Link to="/cart" className="relative flex items-center gap-1.5 text-text-primary hover:text-primary-dark transition-colors">
              <ShoppingBag className="w-4 h-4" />
              <span>Cart</span>
              {itemCount > 0 && (
                <span className="ml-0.5 px-1.5 py-0.5 text-xs font-bold rounded-full bg-accent text-white">
                  {itemCount}
                </span>
              )}
            </Link>
            {isAuthenticated ? (
              <>
                {dashboardHref && (
                  <Link to={dashboardHref} className="flex items-center gap-1 text-accent font-semibold hover:underline">
                    <LayoutDashboard className="w-4 h-4" />
                    <span>Dashboard</span>
                  </Link>
                )}
                <Link to="/orders" className="text-text-primary hover:text-primary-dark transition-colors">Orders</Link>
                <Link to="/profile" className="text-text-primary hover:text-primary-dark transition-colors">Profile</Link>
                <button onClick={logout} className="text-text-secondary hover:text-danger transition-colors">Logout</button>
              </>
            ) : (
              <Link to="/login" className="px-4 py-2 rounded-lg bg-secondary text-primary-light hover:bg-accent hover:text-white transition-colors">
                Login / Register
              </Link>
            )}
          </nav>
        </div>
      </header>
      <main className="flex-1 container mx-auto px-4 py-8">
        <Outlet />
      </main>
      <footer className="bg-secondary text-gray-300 py-8 border-t border-primary/20">
        <div className="container mx-auto px-4 flex flex-col md:flex-row items-center justify-between gap-4 text-sm">
          <div className="flex items-center gap-3">
            <img src="/dalchini-logo.jpg" alt="Dalchini" className="h-9 w-9 rounded-full object-cover border border-primary/40" />
            <div>
              <span className="font-display font-bold tracking-wider text-primary-light">DALCHINI</span>
              <span className="ml-2 font-tagline italic text-gray-300">The Taste of India</span>
            </div>
          </div>
          <p className="text-xs text-gray-400">&copy; {new Date().getFullYear()} DALCHINI — The Taste of India. All rights reserved.</p>
        </div>
      </footer>
    </div>
  );
};
