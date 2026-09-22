import React from 'react';
import { Link, Outlet } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

export const CustomerLayout: React.FC = () => {
  const { isAuthenticated, logout } = useAuth();
  
  return (
    <div className="min-h-screen flex flex-col">
      <header className="sticky top-0 z-40 border-b bg-surface py-4 shadow-sm">
        <div className="container mx-auto px-4 flex items-center justify-between">
          <Link to="/" className="text-2xl font-bold text-primary">Dalchini</Link>
          <nav className="hidden md:flex space-x-6">
            <Link to="/menu" className="text-text-primary hover:text-primary">Menu</Link>
            <Link to="/cart" className="text-text-primary hover:text-primary">Cart</Link>
            {isAuthenticated ? (
              <>
                <Link to="/orders" className="text-text-primary hover:text-primary">Orders</Link>
                <Link to="/profile" className="text-text-primary hover:text-primary">Profile</Link>
                <button onClick={logout} className="text-text-primary hover:text-primary">Logout</button>
              </>
            ) : (
              <Link to="/login" className="text-primary font-medium">Login / Register</Link>
            )}
          </nav>
        </div>
      </header>
      <main className="flex-1 container mx-auto px-4 py-8">
        <Outlet />
      </main>
      <footer className="bg-secondary text-white py-8">
        <div className="container mx-auto px-4 text-center">
          <p>&copy; {new Date().getFullYear()} Dalchini Restaurant. All rights reserved.</p>
        </div>
      </footer>
    </div>
  );
};
