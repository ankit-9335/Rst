import { Route, Navigate } from 'react-router-dom';
import { DeliveryLayout } from '../components/layout/DeliveryLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { DeliveryDashboardPage } from '../pages/delivery/DeliveryDashboardPage';
import { DeliveryHistoryPage } from '../pages/delivery/DeliveryHistoryPage';
import { CustomerProfilePage } from '../pages/customer/CustomerProfilePage';
import { Role } from '../types';

export const DeliveryRoutes = (
  <Route path="delivery" element={<ProtectedRoute allowedRoles={[Role.DELIVERY_PARTNER]} />}>
    <Route element={<DeliveryLayout />}>
      <Route index element={<Navigate to="dashboard" replace />} />
      <Route path="dashboard" element={<DeliveryDashboardPage />} />
      <Route path="active" element={<DeliveryDashboardPage />} />
      <Route path="assignments/:id" element={<DeliveryDashboardPage />} />
      <Route path="history" element={<DeliveryHistoryPage />} />
      <Route path="profile" element={<CustomerProfilePage />} />
    </Route>
  </Route>
);
