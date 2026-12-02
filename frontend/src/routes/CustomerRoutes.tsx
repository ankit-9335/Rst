import { Route } from 'react-router-dom';
import { CustomerLayout } from '../components/layout/CustomerLayout';
import { HomePage } from '../pages/customer/HomePage';
import { MenuPage } from '../pages/customer/MenuPage';
import { CartPage } from '../pages/customer/CartPage';
import { CheckoutPage } from '../pages/customer/CheckoutPage';
import { CustomerOrdersPage } from '../pages/customer/CustomerOrdersPage';
import { OrderDetailsPage } from '../pages/customer/OrderDetailsPage';
import { CustomerProfilePage } from '../pages/customer/CustomerProfilePage';
import { ProtectedRoute } from './ProtectedRoute';
import { Role } from '../types';

export const CustomerRoutes = (
  <Route element={<CustomerLayout />}>
    <Route index element={<HomePage />} />
    <Route path="menu" element={<MenuPage />} />
    <Route path="cart" element={<CartPage />} />
    <Route element={<ProtectedRoute allowedRoles={[Role.CUSTOMER, Role.OWNER, Role.ADMIN, Role.DELIVERY_PARTNER]} />}>
      <Route path="checkout" element={<CheckoutPage />} />
      <Route path="orders" element={<CustomerOrdersPage />} />
      <Route path="orders/:id" element={<OrderDetailsPage />} />
      <Route path="profile" element={<CustomerProfilePage />} />
      <Route path="profile/addresses" element={<CustomerProfilePage />} />
    </Route>
  </Route>
);
