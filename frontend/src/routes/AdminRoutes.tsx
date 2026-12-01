import { Route, Navigate } from 'react-router-dom';
import { DashboardLayout } from '../components/layout/DashboardLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { AdminDashboardPage } from '../pages/admin/AdminDashboardPage';
import { AdminUsersPage } from '../pages/admin/AdminUsersPage';
import { OwnerOrdersPage } from '../pages/owner/OwnerOrdersPage';
import { OwnerCouponsPage } from '../pages/owner/OwnerCouponsPage';
import { OwnerSettingsPage } from '../pages/owner/OwnerSettingsPage';
import { Role } from '../types';

const adminNav = [
  { label: 'Dashboard', href: '/admin/dashboard' },
  { label: 'Users', href: '/admin/users' },
  { label: 'Orders', href: '/admin/orders' },
  { label: 'Coupons', href: '/admin/coupons' },
  { label: 'Restaurant', href: '/admin/restaurant' },
];

export const AdminRoutes = (
  <Route path="admin" element={<ProtectedRoute allowedRoles={[Role.ADMIN]} />}>
    <Route element={<DashboardLayout navItems={adminNav} />}>
      <Route index element={<Navigate to="dashboard" replace />} />
      <Route path="dashboard" element={<AdminDashboardPage />} />
      <Route path="users" element={<AdminUsersPage />} />
      <Route path="orders" element={<OwnerOrdersPage />} />
      <Route path="coupons" element={<OwnerCouponsPage />} />
      <Route path="restaurant" element={<OwnerSettingsPage />} />
    </Route>
  </Route>
);
