import { Route, Navigate } from 'react-router-dom';
import { DashboardLayout } from '../components/layout/DashboardLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { StaffDashboardPage } from '../pages/staff/StaffDashboardPage';
import { Role } from '../types';

const staffNav = [
  { label: 'Dine-In POS & Orders', href: '/staff/dashboard' },
];

export const StaffRoutes = (
  <Route path="staff" element={<ProtectedRoute allowedRoles={[Role.STAFF, Role.OWNER, Role.ADMIN]} />}>
    <Route element={<DashboardLayout navItems={staffNav} />}>
      <Route index element={<Navigate to="dashboard" replace />} />
      <Route path="dashboard" element={<StaffDashboardPage />} />
    </Route>
  </Route>
);
