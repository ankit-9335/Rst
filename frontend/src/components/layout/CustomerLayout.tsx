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
    <div className="min-h-screen flex flex-col bg-background">
      <header className="sticky top-0 z-40 border-b bg-surface py-4 shadow-sm">
        <div className="container mx-auto px-4 flex items-center justify-between">
          <Link to="/" className="text-2xl font-bold text-primary tracking-tight">Dalchini</Link>
          <nav className="flex items-center space-x-5 text-sm font-medium">
            <Link to="/menu" className="text-text-primary hover:text-primary transition-colors">Menu</Link>
            <Link to="/cart" className="relative flex items-center gap-1 text-text-primary hover:text-primary transition-colors">
              <ShoppingBag className="w-4 h-4" />
              <span>Cart</span>
              {itemCount > 0 && (
                <span className="ml-1 px-1.5 py-0.5 text-xs font-bold rounded-full bg-primary text-white">
                  {itemCount}
                </span>
              )}
            </Link>
            {isAuthenticated ? (
              <>
                {dashboardHref && (
                  <Link to={dashboardHref} className="flex items-center gap-1 text-primary font-semibold hover:underline">
                    <LayoutDashboard className="w-4 h-4" />
                    <span>Dashboard</span>
                  </Link>
                )}
                <Link to="/orders" className="text-text-primary hover:text-primary transition-colors">Orders</Link>
                <Link to="/profile" className="text-text-primary hover:text-primary transition-colors">Profile</Link>
                <button onClick={logout} className="text-text-secondary hover:text-danger transition-colors">Logout</button>
              </>
            ) : (
              <Link to="/login" className="px-4 py-2 rounded-lg bg-primary text-white hover:bg-primary-dark transition-colors">
                Login / Register
              </Link>
            )}
          </nav>
        </div>
      </header>
      <main className="flex-1 container mx-auto px-4 py-8">
        <Outlet />
      </main>
      <footer className="bg-secondary text-white py-8">
        <div className="container mx-auto px-4 text-center text-sm text-gray-300">
          <p>&copy; {new Date().getFullYear()} Dalchini Restaurant. All rights reserved.</p>
        </div>
      </footer>
    </div>
  );
};
