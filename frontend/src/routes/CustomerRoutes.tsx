import { Route } from 'react-router-dom';
import { CustomerLayout } from '../components/layout/CustomerLayout';
import { HomePage } from '../pages/customer/HomePage';
import { MenuPage } from '../pages/customer/MenuPage';
import { ProtectedRoute } from './ProtectedRoute';
import { Role } from '../types';

export const CustomerRoutes = (
  <Route element={<CustomerLayout />}>
    <Route index element={<HomePage />} />
    <Route path="menu" element={<MenuPage />} />
    <Route path="cart" element={<div>Cart</div>} />
    <Route element={<ProtectedRoute allowedRoles={[Role.CUSTOMER]} />}>
      <Route path="checkout" element={<div>Checkout</div>} />
      <Route path="orders" element={<div>Orders</div>} />
      <Route path="orders/:id" element={<div>Order Detail</div>} />
      <Route path="profile" element={<div>Profile</div>} />
      <Route path="profile/addresses" element={<div>Addresses</div>} />
    </Route>
  </Route>
);
