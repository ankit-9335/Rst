import { Route } from 'react-router-dom';
import { DashboardLayout } from '../components/layout/DashboardLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { Role } from '../types';

const ownerNav = [
  { label: 'Dashboard', href: '/owner/dashboard' },
  { label: 'Orders', href: '/owner/orders' },
  { label: 'Menu', href: '/owner/menu' },
  { label: 'Coupons', href: '/owner/coupons' },
  { label: 'Settings', href: '/owner/settings' },
];

export const OwnerRoutes = (
  <Route path="owner" element={<ProtectedRoute allowedRoles={[Role.OWNER, Role.ADMIN]} />}>
    <Route element={<DashboardLayout navItems={ownerNav} />}>
      <Route path="dashboard" element={<div>Owner Dashboard</div>} />
      <Route path="orders" element={<div>Orders</div>} />
      <Route path="orders/:id" element={<div>Order Detail</div>} />
      <Route path="menu" element={<div>Menu Management</div>} />
      <Route path="menu/foods/new" element={<div>Add Food</div>} />
      <Route path="menu/foods/:id" element={<div>Edit Food</div>} />
      <Route path="coupons" element={<div>Coupons</div>} />
      <Route path="settings" element={<div>Restaurant Settings</div>} />
    </Route>
  </Route>
);
