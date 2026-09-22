import fs from 'fs';
import path from 'path';

const files = {
  'src/lib/axios.ts': `import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token && config.headers) {
    config.headers.Authorization = \`Bearer \${token}\`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

export default api;
`,
  'src/contexts/AuthContext.tsx': `import React, { createContext, useState, useEffect } from 'react';
import type { User } from '../types';
import api from '../lib/axios';

interface AuthContextType {
  user: User | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (data: any) => Promise<void>;
  register: (data: any) => Promise<void>;
  logout: () => void;
}

export const AuthContext = createContext<AuthContextType | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (token) {
      api.get('/auth/me').then(res => {
        setUser(res.data);
      }).catch(() => {
        localStorage.removeItem('token');
      }).finally(() => {
        setIsLoading(false);
      });
    } else {
      setIsLoading(false);
    }
  }, []);

  const login = async (data: any) => {
    const res = await api.post('/auth/login', data);
    localStorage.setItem('token', res.data.token);
    setUser(res.data.user);
  };

  const register = async (data: any) => {
    const res = await api.post('/auth/register', data);
    localStorage.setItem('token', res.data.token);
    setUser(res.data.user);
  };

  const logout = () => {
    localStorage.removeItem('token');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, isAuthenticated: !!user, isLoading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
};
`,
  'src/contexts/CartContext.tsx': `import React, { createContext, useState } from 'react';
import type { Cart, CartItem, Food } from '../types';

interface CartContextType {
  cart: Cart;
  addItem: (food: Food, quantity: number, variant?: string, addons?: any[]) => void;
  removeItem: (itemId: string) => void;
  updateQuantity: (itemId: string, quantity: number) => void;
  clearCart: () => void;
  itemCount: number;
  subtotal: number;
}

export const CartContext = createContext<CartContextType | null>(null);

export const CartProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [cart, setCart] = useState<Cart>({ id: 'local', items: [] });

  const addItem = (food: Food, quantity: number, variant?: string, addons?: any[]) => {
    const newItem: CartItem = {
      id: Math.random().toString(),
      food,
      quantity,
      variant,
      addons
    };
    setCart(prev => ({ ...prev, items: [...prev.items, newItem] }));
  };

  const removeItem = (itemId: string) => {
    setCart(prev => ({ ...prev, items: prev.items.filter(i => i.id !== itemId) }));
  };

  const updateQuantity = (itemId: string, quantity: number) => {
    setCart(prev => ({
      ...prev,
      items: prev.items.map(i => i.id === itemId ? { ...i, quantity } : i)
    }));
  };

  const clearCart = () => setCart({ id: 'local', items: [] });

  const itemCount = cart.items.reduce((acc, item) => acc + item.quantity, 0);
  const subtotal = cart.items.reduce((acc, item) => acc + (item.food.basePrice * item.quantity), 0);

  return (
    <CartContext.Provider value={{ cart, addItem, removeItem, updateQuantity, clearCart, itemCount, subtotal }}>
      {children}
    </CartContext.Provider>
  );
};
`,
  'src/hooks/useAuth.ts': `import { useContext } from 'react';\nimport { AuthContext } from '../contexts/AuthContext';\nexport const useAuth = () => {\n  const context = useContext(AuthContext);\n  if (!context) throw new Error('useAuth must be used within AuthProvider');\n  return context;\n};\n`,
  'src/hooks/useCart.ts': `import { useContext } from 'react';\nimport { CartContext } from '../contexts/CartContext';\nexport const useCart = () => {\n  const context = useContext(CartContext);\n  if (!context) throw new Error('useCart must be used within CartProvider');\n  return context;\n};\n`,
  'src/components/ui/Button.tsx': `import React from 'react';
import { cva, type VariantProps } from 'class-variance-authority';
import { cn } from '../../lib/utils';
import { Spinner } from './Spinner';

const buttonVariants = cva(
  'inline-flex items-center justify-center rounded-md text-sm font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary disabled:pointer-events-none disabled:opacity-50',
  {
    variants: {
      variant: {
        primary: 'bg-primary text-white hover:bg-primary-dark',
        secondary: 'bg-secondary text-white hover:bg-gray-800',
        outline: 'border border-border bg-transparent hover:bg-gray-100 text-text-primary',
        ghost: 'hover:bg-gray-100 text-text-primary',
        danger: 'bg-danger text-white hover:bg-red-700',
      },
      size: {
        sm: 'h-8 px-3 text-xs',
        md: 'h-10 px-4 py-2',
        lg: 'h-12 px-8 text-lg',
      },
      fullWidth: {
        true: 'w-full',
      }
    },
    defaultVariants: {
      variant: 'primary',
      size: 'md',
    },
  }
);

export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement>, VariantProps<typeof buttonVariants> {
  isLoading?: boolean;
}

export const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant, size, fullWidth, isLoading, children, disabled, ...props }, ref) => {
    return (
      <button
        className={cn(buttonVariants({ variant, size, fullWidth, className }))}
        ref={ref}
        disabled={disabled || isLoading}
        {...props}
      >
        {isLoading && <Spinner className="mr-2 h-4 w-4" />}
        {children}
      </button>
    );
  }
);
Button.displayName = 'Button';
`,
  'src/components/ui/Input.tsx': `import React from 'react';
import { cn } from '../../lib/utils';

export interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  error?: string;
  helperText?: string;
}

export const Input = React.forwardRef<HTMLInputElement, InputProps>(
  ({ className, label, error, helperText, ...props }, ref) => {
    return (
      <div className="w-full">
        {label && <label className="block text-sm font-medium text-text-primary mb-1">{label}</label>}
        <input
          className={cn(
            "flex h-10 w-full rounded-md border border-border bg-transparent px-3 py-2 text-sm placeholder:text-text-secondary focus:outline-none focus:ring-2 focus:ring-primary disabled:cursor-not-allowed disabled:opacity-50",
            error && "border-danger focus:ring-danger",
            className
          )}
          ref={ref}
          {...props}
        />
        {error && <p className="mt-1 text-sm text-danger">{error}</p>}
        {helperText && !error && <p className="mt-1 text-sm text-text-secondary">{helperText}</p>}
      </div>
    );
  }
);
Input.displayName = 'Input';
`,
  'src/components/ui/Badge.tsx': `import React from 'react';
import { cva, type VariantProps } from 'class-variance-authority';
import { cn } from '../../lib/utils';

const badgeVariants = cva(
  'inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold transition-colors focus:outline-none focus:ring-2 focus:ring-ring focus:ring-offset-2',
  {
    variants: {
      variant: {
        success: 'border-transparent bg-success/10 text-success',
        warning: 'border-transparent bg-warning/10 text-warning',
        danger: 'border-transparent bg-danger/10 text-danger',
        info: 'border-transparent bg-blue-100 text-blue-800',
        neutral: 'border-transparent bg-gray-100 text-gray-800',
      },
      size: {
        sm: 'text-[10px] px-2 py-0',
        md: 'text-xs px-2.5 py-0.5',
      }
    },
    defaultVariants: {
      variant: 'neutral',
      size: 'md',
    },
  }
);

export interface BadgeProps extends React.HTMLAttributes<HTMLDivElement>, VariantProps<typeof badgeVariants> {}

export function Badge({ className, variant, size, ...props }: BadgeProps) {
  return <div className={cn(badgeVariants({ variant, size }), className)} {...props} />;
}
`,
  'src/components/ui/Spinner.tsx': `import React from 'react';
import { cn } from '../../lib/utils';

export const Spinner: React.FC<{ className?: string }> = ({ className }) => {
  return (
    <svg
      className={cn("animate-spin h-5 w-5 text-current", className)}
      xmlns="http://www.w3.org/2000/svg"
      fill="none"
      viewBox="0 0 24 24"
    >
      <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4"></circle>
      <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
    </svg>
  );
};
`,
  'src/components/ui/Modal.tsx': `import React, { useEffect } from 'react';
import { cn } from '../../lib/utils';

interface ModalProps {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  children: React.ReactNode;
}

export const Modal: React.FC<ModalProps> = ({ isOpen, onClose, title, children }) => {
  useEffect(() => {
    const handleEsc = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    if (isOpen) {
      document.addEventListener('keydown', handleEsc);
      document.body.style.overflow = 'hidden';
    }
    return () => {
      document.removeEventListener('keydown', handleEsc);
      document.body.style.overflow = 'unset';
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="fixed inset-0 bg-black/50" onClick={onClose}></div>
      <div className="relative z-50 w-full max-w-md rounded-lg bg-surface p-6 shadow-lg sm:p-8">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-lg font-bold">{title}</h2>
          <button onClick={onClose} className="text-gray-500 hover:text-gray-700">&times;</button>
        </div>
        <div>{children}</div>
      </div>
    </div>
  );
};
`,
  'src/components/ui/index.ts': `export * from './Button';\nexport * from './Input';\nexport * from './Badge';\nexport * from './Modal';\nexport * from './Spinner';\n`,
  
  'src/components/layout/CustomerLayout.tsx': `import React from 'react';
import { Link, Outlet } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

export const CustomerLayout: React.FC = () => {
  const { isAuthenticated, logout } = useAuth();
  
  return (
    <div className="min-h-screen flex flex-col">
      <header className="sticky top-0 z-40 border-b bg-surface py-4 shadow-sm">
        <div className="container mx-auto px-4 flex items-center justify-between">
          <Link to="/" className="text-2xl font-bold text-primary">Dalchini</Link>
          <nav className="hidden md:flex space-x-6">
            <Link to="/menu" className="text-text-primary hover:text-primary">Menu</Link>
            <Link to="/cart" className="text-text-primary hover:text-primary">Cart</Link>
            {isAuthenticated ? (
              <>
                <Link to="/orders" className="text-text-primary hover:text-primary">Orders</Link>
                <Link to="/profile" className="text-text-primary hover:text-primary">Profile</Link>
                <button onClick={logout} className="text-text-primary hover:text-primary">Logout</button>
              </>
            ) : (
              <Link to="/login" className="text-primary font-medium">Login / Register</Link>
            )}
          </nav>
        </div>
      </header>
      <main className="flex-1 container mx-auto px-4 py-8">
        <Outlet />
      </main>
      <footer className="bg-secondary text-white py-8">
        <div className="container mx-auto px-4 text-center">
          <p>&copy; {new Date().getFullYear()} Dalchini Restaurant. All rights reserved.</p>
        </div>
      </footer>
    </div>
  );
};
`,
  'src/components/layout/DashboardLayout.tsx': `import React from 'react';
import { Link, Outlet } from 'react-router-dom';

interface DashboardLayoutProps {
  navItems: { label: string; href: string }[];
}

export const DashboardLayout: React.FC<DashboardLayoutProps> = ({ navItems }) => {
  return (
    <div className="min-h-screen flex bg-background">
      <aside className="w-64 bg-surface border-r hidden md:block">
        <div className="p-4 border-b">
          <h2 className="text-xl font-bold text-primary">Dashboard</h2>
        </div>
        <nav className="p-4 space-y-2">
          {navItems.map(item => (
            <Link key={item.href} to={item.href} className="block px-4 py-2 rounded-md hover:bg-gray-100 text-text-primary">
              {item.label}
            </Link>
          ))}
        </nav>
      </aside>
      <div className="flex-1 flex flex-col">
        <header className="bg-surface border-b p-4 flex justify-between items-center">
          <div className="md:hidden font-bold">Dashboard</div>
          <div className="ml-auto">Profile</div>
        </header>
        <main className="flex-1 p-6 overflow-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
`,
  'src/components/layout/DeliveryLayout.tsx': `import React from 'react';
import { Link, Outlet } from 'react-router-dom';

export const DeliveryLayout: React.FC = () => {
  return (
    <div className="min-h-screen flex flex-col bg-background pb-16">
      <header className="bg-surface border-b p-4 flex justify-between items-center">
        <h1 className="font-bold text-lg">Delivery Partner</h1>
        <div>Online</div>
      </header>
      <main className="flex-1 p-4">
        <Outlet />
      </main>
      <nav className="fixed bottom-0 w-full bg-surface border-t flex justify-around p-3 text-sm">
        <Link to="/delivery/dashboard" className="flex flex-col items-center">Dashboard</Link>
        <Link to="/delivery/active" className="flex flex-col items-center">Active</Link>
        <Link to="/delivery/history" className="flex flex-col items-center">History</Link>
        <Link to="/delivery/profile" className="flex flex-col items-center">Profile</Link>
      </nav>
    </div>
  );
};
`,
  'src/pages/customer/HomePage.tsx': `import React from 'react';
import { Link } from 'react-router-dom';
import { Button } from '../../components/ui';

export const HomePage: React.FC = () => {
  return (
    <div className="flex flex-col items-center justify-center min-h-[60vh] text-center">
      <h1 className="text-4xl md:text-6xl font-bold text-primary mb-6">Welcome to Dalchini</h1>
      <p className="text-xl text-text-secondary mb-8 max-w-2xl">
        Experience the authentic taste of premium cuisine, delivered right to your doorstep or ready for pickup.
      </p>
      <Link to="/menu">
        <Button size="lg">Explore Menu</Button>
      </Link>
    </div>
  );
};
`,
  'src/pages/customer/MenuPage.tsx': `import React from 'react';

export const MenuPage: React.FC = () => {
  return (
    <div>
      <h1 className="text-3xl font-bold mb-6">Our Menu</h1>
      <p className="text-text-secondary">Coming soon...</p>
    </div>
  );
};
`,
  'src/pages/auth/LoginPage.tsx': `import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import * as z from 'zod';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { Input, Button } from '../../components/ui';

const loginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(6),
});

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (data: any) => {
    try {
      await login(data);
      navigate('/'); // Role-based redirect can be added here
    } catch (error) {
      console.error(error);
    }
  };

  return (
    <div className="max-w-md mx-auto mt-12 bg-surface p-8 rounded-lg shadow">
      <h2 className="text-2xl font-bold mb-6 text-center">Login to Dalchini</h2>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <Input label="Email" {...register('email')} error={errors.email?.message as string} />
        <Input label="Password" type="password" {...register('password')} error={errors.password?.message as string} />
        <Button type="submit" fullWidth isLoading={isSubmitting}>Login</Button>
      </form>
      <div className="mt-4 text-center">
        <Link to="/register" className="text-primary hover:underline">Don't have an account? Register</Link>
      </div>
    </div>
  );
};
`,
  'src/pages/auth/RegisterPage.tsx': `import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import * as z from 'zod';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { Input, Button } from '../../components/ui';

const registerSchema = z.object({
  firstName: z.string().min(2),
  lastName: z.string().min(2),
  email: z.string().email(),
  phone: z.string().min(10),
  password: z.string().min(6),
  confirmPassword: z.string()
}).refine(data => data.password === data.confirmPassword, {
  message: "Passwords don't match",
  path: ["confirmPassword"]
});

export const RegisterPage: React.FC = () => {
  const { register: registerUser } = useAuth();
  const navigate = useNavigate();
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(registerSchema),
  });

  const onSubmit = async (data: any) => {
    try {
      await registerUser(data);
      navigate('/');
    } catch (error) {
      console.error(error);
    }
  };

  return (
    <div className="max-w-md mx-auto mt-12 bg-surface p-8 rounded-lg shadow">
      <h2 className="text-2xl font-bold mb-6 text-center">Create an Account</h2>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div className="flex gap-4">
          <Input label="First Name" {...register('firstName')} error={errors.firstName?.message as string} />
          <Input label="Last Name" {...register('lastName')} error={errors.lastName?.message as string} />
        </div>
        <Input label="Email" type="email" {...register('email')} error={errors.email?.message as string} />
        <Input label="Phone" {...register('phone')} error={errors.phone?.message as string} />
        <Input label="Password" type="password" {...register('password')} error={errors.password?.message as string} />
        <Input label="Confirm Password" type="password" {...register('confirmPassword')} error={errors.confirmPassword?.message as string} />
        <Button type="submit" fullWidth isLoading={isSubmitting}>Register</Button>
      </form>
      <div className="mt-4 text-center">
        <Link to="/login" className="text-primary hover:underline">Already have an account? Login</Link>
      </div>
    </div>
  );
};
`,
  'src/routes/ProtectedRoute.tsx': `import React from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import type { Role } from '../types';

export const ProtectedRoute: React.FC<{ allowedRoles?: Role[] }> = ({ allowedRoles }) => {
  const { user, isAuthenticated, isLoading } = useAuth();

  if (isLoading) return <div>Loading...</div>;

  if (!isAuthenticated) return <Navigate to="/login" replace />;

  if (allowedRoles && user && !allowedRoles.includes(user.role)) {
    return <Navigate to="/" replace />;
  }

  return <Outlet />;
};
`,
  'src/routes/CustomerRoutes.tsx': `import React from 'react';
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
    <Route path="checkout" element={<ProtectedRoute allowedRoles={[Role.CUSTOMER]}><div/></ProtectedRoute>} />
    <Route path="orders" element={<ProtectedRoute allowedRoles={[Role.CUSTOMER]}><div/></ProtectedRoute>} />
    <Route path="orders/:id" element={<ProtectedRoute allowedRoles={[Role.CUSTOMER]}><div/></ProtectedRoute>} />
    <Route path="profile" element={<ProtectedRoute allowedRoles={[Role.CUSTOMER]}><div/></ProtectedRoute>} />
  </Route>
);
`,
  'src/routes/OwnerRoutes.tsx': `import React from 'react';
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
  <Route path="owner" element={<ProtectedRoute allowedRoles={[Role.OWNER, Role.ADMIN]}><DashboardLayout navItems={ownerNav} /></ProtectedRoute>}>
    <Route path="dashboard" element={<div>Owner Dashboard</div>} />
    <Route path="orders" element={<div>Orders</div>} />
    <Route path="menu" element={<div>Menu Management</div>} />
    <Route path="coupons" element={<div>Coupons</div>} />
    <Route path="settings" element={<div>Settings</div>} />
  </Route>
);
`,
  'src/routes/DeliveryRoutes.tsx': `import React from 'react';
import { Route } from 'react-router-dom';
import { DeliveryLayout } from '../components/layout/DeliveryLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { Role } from '../types';

export const DeliveryRoutes = (
  <Route path="delivery" element={<ProtectedRoute allowedRoles={[Role.DELIVERY_PARTNER]}><DeliveryLayout /></ProtectedRoute>}>
    <Route path="dashboard" element={<div>Delivery Dashboard</div>} />
    <Route path="active" element={<div>Active Order</div>} />
    <Route path="history" element={<div>History</div>} />
    <Route path="profile" element={<div>Profile</div>} />
  </Route>
);
`,
  'src/routes/AdminRoutes.tsx': `import React from 'react';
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
  { label: 'Audit Logs', href: '/admin/audit-logs' },
];

export const AdminRoutes = (
  <Route path="admin" element={<ProtectedRoute allowedRoles={[Role.ADMIN]}><DashboardLayout navItems={adminNav} /></ProtectedRoute>}>
    <Route path="dashboard" element={<div>Admin Dashboard</div>} />
    <Route path="users" element={<div>Users</div>} />
    <Route path="orders" element={<div>Orders</div>} />
    <Route path="payments" element={<div>Payments</div>} />
    <Route path="delivery-partners" element={<div>Delivery Partners</div>} />
    <Route path="audit-logs" element={<div>Audit Logs</div>} />
  </Route>
);
`,
  'src/App.tsx': `import React from 'react';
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
      {/* Auth routes */}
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
`,
  'src/main.tsx': `import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { Toaster } from 'react-hot-toast';
import App from './App';
import './index.css';
import { queryClient } from './lib/queryClient';
import { AuthProvider } from './contexts/AuthContext';
import { CartProvider } from './contexts/CartContext';

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <BrowserRouter>
      <QueryClientProvider client={queryClient}>
        <AuthProvider>
          <CartProvider>
            <App />
            <Toaster position="top-right" />
          </CartProvider>
        </AuthProvider>
      </QueryClientProvider>
    </BrowserRouter>
  </React.StrictMode>
);
`,
  '.env': `VITE_API_URL=http://localhost:8080/api\n`,
  '.env.example': `VITE_API_URL=http://localhost:8080/api\n`,
  '.prettierrc': `{
  "semi": true,
  "singleQuote": true,
  "trailingComma": "es5",
  "printWidth": 100,
  "tabWidth": 2
}
`
};

for (const [filepath, content] of Object.entries(files)) {
  const fullPath = path.join('c:/Users/ankit/Desktop/dalchini/frontend', filepath);
  fs.mkdirSync(path.dirname(fullPath), { recursive: true });
  fs.writeFileSync(fullPath, content, 'utf8');
}
console.log('All files created!');
