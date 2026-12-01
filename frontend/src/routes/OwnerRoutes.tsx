import { Route, Navigate } from 'react-router-dom';
import { DashboardLayout } from '../components/layout/DashboardLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { OwnerDashboardPage } from '../pages/owner/OwnerDashboardPage';
import { OwnerOrdersPage } from '../pages/owner/OwnerOrdersPage';
import { OwnerMenuPage } from '../pages/owner/OwnerMenuPage';
import { OwnerCouponsPage } from '../pages/owner/OwnerCouponsPage';
import { OwnerSettingsPage } from '../pages/owner/OwnerSettingsPage';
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
      <Route index element={<Navigate to="dashboard" replace />} />
      <Route path="dashboard" element={<OwnerDashboardPage />} />
      <Route path="orders" element={<OwnerOrdersPage />} />
      <Route path="orders/:id" element={<OwnerOrdersPage />} />
      <Route path="menu" element={<OwnerMenuPage />} />
      <Route path="coupons" element={<OwnerCouponsPage />} />
      <Route path="settings" element={<OwnerSettingsPage />} />
    </Route>
  </Route>
);
