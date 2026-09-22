import { Route } from 'react-router-dom';
import { DashboardLayout } from '../components/layout/DashboardLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { Role } from '../types';

const adminNav = [
  { label: 'Dashboard', href: '/admin/dashboard' },
  { label: 'Users', href: '/admin/users' },
  { label: 'Orders', href: '/admin/orders' },
  { label: 'Payments', href: '/admin/payments' },
  { label: 'Delivery Partners', href: '/admin/delivery-partners' },
  { label: 'Coupons', href: '/admin/coupons' },
  { label: 'Audit Logs', href: '/admin/audit-logs' },
];

export const AdminRoutes = (
  <Route path="admin" element={<ProtectedRoute allowedRoles={[Role.ADMIN]} />}>
    <Route element={<DashboardLayout navItems={adminNav} />}>
      <Route path="dashboard" element={<div>Admin Dashboard</div>} />
      <Route path="users" element={<div>User Management</div>} />
      <Route path="users/:id" element={<div>User Detail</div>} />
      <Route path="orders" element={<div>All Orders</div>} />
      <Route path="orders/:id" element={<div>Order Detail</div>} />
      <Route path="payments" element={<div>Payments</div>} />
      <Route path="refunds" element={<div>Refunds</div>} />
      <Route path="delivery-partners" element={<div>Delivery Partners</div>} />
      <Route path="coupons" element={<div>Coupons</div>} />
      <Route path="audit-logs" element={<div>Audit Logs</div>} />
      <Route path="restaurant" element={<div>Restaurant</div>} />
    </Route>
  </Route>
);
