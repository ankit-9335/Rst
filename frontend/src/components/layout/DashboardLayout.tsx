import React from 'react';
import { Link, Outlet } from 'react-router-dom';

interface DashboardLayoutProps {
  navItems: { label: string; href: string }[];
}

export const DashboardLayout: React.FC<DashboardLayoutProps> = ({ navItems }) => {
  return (
    <div className="min-h-screen flex bg-background">
      <aside className="w-64 bg-surface border-r hidden md:block">
        <div className="p-4 border-b">
          <h2 className="text-xl font-bold text-primary">Dashboard</h2>
        </div>
        <nav className="p-4 space-y-2">
          {navItems.map(item => (
            <Link key={item.href} to={item.href} className="block px-4 py-2 rounded-md hover:bg-gray-100 text-text-primary">
              {item.label}
            </Link>
          ))}
        </nav>
      </aside>
      <div className="flex-1 flex flex-col">
        <header className="bg-surface border-b p-4 flex justify-between items-center">
          <div className="md:hidden font-bold">Dashboard</div>
          <div className="ml-auto">Profile</div>
        </header>
        <main className="flex-1 p-6 overflow-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
