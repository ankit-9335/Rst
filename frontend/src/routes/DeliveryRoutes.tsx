import { Route } from 'react-router-dom';
import { DeliveryLayout } from '../components/layout/DeliveryLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { Role } from '../types';

export const DeliveryRoutes = (
  <Route path="delivery" element={<ProtectedRoute allowedRoles={[Role.DELIVERY_PARTNER]} />}>
    <Route element={<DeliveryLayout />}>
      <Route path="dashboard" element={<div>Delivery Dashboard</div>} />
      <Route path="active" element={<div>Active Delivery</div>} />
      <Route path="assignments/:id" element={<div>Assignment Detail</div>} />
      <Route path="history" element={<div>Delivery History</div>} />
      <Route path="profile" element={<div>Profile</div>} />
    </Route>
  </Route>
);
