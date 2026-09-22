import { Routes, Route } from 'react-router-dom';
import { CustomerRoutes } from './routes/CustomerRoutes';
import { OwnerRoutes } from './routes/OwnerRoutes';
import { DeliveryRoutes } from './routes/DeliveryRoutes';
import { AdminRoutes } from './routes/AdminRoutes';
import { LoginPage } from './pages/auth/LoginPage';
import { RegisterPage } from './pages/auth/RegisterPage';
import { CustomerLayout } from './components/layout/CustomerLayout';

function App() {
  return (
    <Routes>
      {/* Auth routes (inside customer layout) */}
      <Route element={<CustomerLayout />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
      </Route>

      {/* Feature Routes */}
      {CustomerRoutes}
      {OwnerRoutes}
      {DeliveryRoutes}
      {AdminRoutes}
    </Routes>
  );
}

export default App;
