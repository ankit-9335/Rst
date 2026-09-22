import React from 'react';
import { Link, Outlet } from 'react-router-dom';

export const DeliveryLayout: React.FC = () => {
  return (
    <div className="min-h-screen flex flex-col bg-background pb-16">
      <header className="bg-surface border-b p-4 flex justify-between items-center">
        <h1 className="font-bold text-lg">Delivery Partner</h1>
        <div>Online</div>
      </header>
      <main className="flex-1 p-4">
        <Outlet />
      </main>
      <nav className="fixed bottom-0 w-full bg-surface border-t flex justify-around p-3 text-sm">
        <Link to="/delivery/dashboard" className="flex flex-col items-center">Dashboard</Link>
        <Link to="/delivery/active" className="flex flex-col items-center">Active</Link>
        <Link to="/delivery/history" className="flex flex-col items-center">History</Link>
        <Link to="/delivery/profile" className="flex flex-col items-center">Profile</Link>
      </nav>
    </div>
  );
};
