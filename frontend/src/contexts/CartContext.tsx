import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import toast from 'react-hot-toast';
import api from '../lib/axios';
import { AuthContext } from './AuthContext';
import type { Cart, CartItem, Food } from '../types';

const GUEST_CART_KEY = 'dalchini_guest_cart';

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

function mapServerCart(data: any): Cart {
  if (!data) return { id: 'server', items: [] };
  const items: CartItem[] = (data.items || []).map((it: any) => ({
    id: String(it.id),
    quantity: Number(it.quantity || 1),
    variant: it.variant?.name,
    addons: it.addons || [],
    specialInstructions: it.specialInstructions,
    food: {
      id: Number(it.foodId),
      name: it.foodName,
      description: '',
      basePrice: Number(it.unitPrice ?? 0),
      discountPercent: 0,
      imageUrl: it.foodImage,
      isVegetarian: Boolean(it.isVegetarian),
      isAvailable: true,
      preparationTimeMinutes: 20,
      category: { id: 0, name: '', sortOrder: 0 },
    },
  }));
  return {
    id: String(data.id ?? 'server'),
    items,
    restaurantId: data.restaurantId,
  };
}

export const CartProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const auth = useContext(AuthContext);
  const isAuthenticated = Boolean(auth?.isAuthenticated);

  const [cart, setCart] = useState<Cart>(() => {
    try {
      const raw = localStorage.getItem(GUEST_CART_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && Array.isArray(parsed.items)) return parsed;
      }
    } catch {
      // Ignore storage errors
    }
    return { id: 'local', items: [] };
  });

  const [serverSubtotal, setServerSubtotal] = useState<number | null>(null);

  const applyServerResponse = useCallback((data: any) => {
    setCart(mapServerCart(data));
    setServerSubtotal(data?.subtotal != null ? Number(data.subtotal) : null);
  }, []);

  // Sync guest cart to backend on login, then hydrate from backend /cart
  useEffect(() => {
    if (!isAuthenticated) {
      setServerSubtotal(null);
      return;
    }

    let cancelled = false;
    (async () => {
      try {
        const rawGuest = localStorage.getItem(GUEST_CART_KEY);
        if (rawGuest) {
          const parsed = JSON.parse(rawGuest);
          if (parsed?.items?.length > 0) {
            for (const item of parsed.items) {
              await api.post('/cart/items', {
                foodId: item.food.id,
                quantity: item.quantity,
              });
            }
          }
          localStorage.removeItem(GUEST_CART_KEY);
        }
        const res = await api.get('/cart');
        if (!cancelled) {
          applyServerResponse(res.data.data);
        }
      } catch {
        // Leave existing state if fetch fails
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [isAuthenticated, applyServerResponse]);

  // Persist guest cart locally when unauthenticated
  useEffect(() => {
    if (isAuthenticated) return;
    try {
      localStorage.setItem(GUEST_CART_KEY, JSON.stringify(cart));
    } catch {
      // Ignore storage errors
    }
  }, [cart, isAuthenticated]);

  const addItem = (food: Food, quantity: number, variant?: string, addons?: any[]) => {
    if (isAuthenticated) {
      api
        .post('/cart/items', { foodId: food.id, quantity })
        .then((res) => applyServerResponse(res.data.data))
        .catch((err: any) => toast.error(err?.response?.data?.message || 'Could not add item to cart'));
      return;
    }

    setCart((prev) => {
      const existing = prev.items.find((i) => i.food.id === food.id && i.variant === variant);
      if (existing) {
        return {
          ...prev,
          items: prev.items.map((i) =>
            i.id === existing.id ? { ...i, quantity: i.quantity + quantity } : i
          ),
        };
      }
      const newItem: CartItem = {
        id: Math.random().toString(),
        food,
        quantity,
        variant,
        addons,
      };
      return { ...prev, items: [...prev.items, newItem] };
    });
  };

  const removeItem = (itemId: string) => {
    if (isAuthenticated) {
      api
        .delete(`/cart/items/${itemId}`)
        .then((res) => applyServerResponse(res.data.data))
        .catch((err: any) => toast.error(err?.response?.data?.message || 'Could not remove item'));
      return;
    }
    setCart((prev) => ({ ...prev, items: prev.items.filter((i) => i.id !== itemId) }));
  };

  const updateQuantity = (itemId: string, quantity: number) => {
    if (isAuthenticated) {
      api
        .put(`/cart/items/${itemId}?quantity=${quantity}`)
        .then((res) => applyServerResponse(res.data.data))
        .catch((err: any) => toast.error(err?.response?.data?.message || 'Could not update cart'));
      return;
    }
    if (quantity <= 0) {
      removeItem(itemId);
      return;
    }
    setCart((prev) => ({
      ...prev,
      items: prev.items.map((i) => (i.id === itemId ? { ...i, quantity } : i)),
    }));
  };

  const clearCart = () => {
    if (isAuthenticated) {
      api
        .delete('/cart')
        .then((res) => applyServerResponse(res.data.data))
        .catch(() => {
          setCart({ id: 'server', items: [] });
          setServerSubtotal(0);
        });
      return;
    }
    setCart({ id: 'local', items: [] });
    localStorage.removeItem(GUEST_CART_KEY);
  };

  const itemCount = cart.items.reduce((sum, item) => sum + item.quantity, 0);
  const localSubtotal = cart.items.reduce((sum, item) => {
    const discount = item.food.discountPercent || 0;
    const effective = item.food.basePrice * (1 - discount / 100);
    return sum + effective * item.quantity;
  }, 0);
  const subtotal = isAuthenticated && serverSubtotal !== null ? serverSubtotal : Number(localSubtotal.toFixed(2));

  return (
    <CartContext.Provider
      value={{
        cart,
        addItem,
        removeItem,
        updateQuantity,
        clearCart,
        itemCount,
        subtotal,
      }}
    >
      {children}
    </CartContext.Provider>
  );
};
