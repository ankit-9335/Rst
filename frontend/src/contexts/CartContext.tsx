import React, { createContext, useState } from 'react';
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
