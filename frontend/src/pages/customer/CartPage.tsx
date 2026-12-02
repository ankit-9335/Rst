import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Trash2, Plus, Minus, ShoppingBag } from 'lucide-react';
import api from '../../lib/axios';
import { useCart } from '../../hooks/useCart';
import { useAuth } from '../../hooks/useAuth';
import { Button } from '../../components/ui';

export const CartPage: React.FC = () => {
  const { cart, subtotal, updateQuantity, removeItem, clearCart } = useCart();
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();

  const { data: restaurant } = useQuery({
    queryKey: ['restaurant'],
    queryFn: async () => (await api.get('/restaurant')).data.data,
  });

  const deliveryFee = cart.items.length > 0 ? Number(restaurant?.baseDeliveryFee ?? 40) : 0;
  const total = subtotal + deliveryFee;

  if (cart.items.length === 0) {
    return (
      <div className="max-w-xl mx-auto text-center py-16 bg-surface border border-border rounded-xl p-8">
        <ShoppingBag className="w-12 h-12 text-text-secondary mx-auto mb-4" />
        <h2 className="text-2xl font-bold text-text-primary mb-2">Your cart is empty</h2>
        <p className="text-text-secondary mb-6">Add some delicious dishes from our menu to get started.</p>
        <Link to="/menu">
          <Button>Browse Menu</Button>
        </Link>
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto grid grid-cols-1 lg:grid-cols-3 gap-8">
      <div className="lg:col-span-2 space-y-4">
        <div className="flex items-center justify-between">
          <h1 className="text-2xl font-bold text-text-primary">Your Cart</h1>
          <button onClick={clearCart} className="text-sm text-danger hover:underline">
            Clear Cart
          </button>
        </div>
        {cart.items.map((item) => {
          const unitPrice = Number(
            (item.food.basePrice * (1 - (item.food.discountPercent || 0) / 100)).toFixed(2)
          );
          return (
          <div
            key={item.id}
            className="bg-surface border border-border rounded-xl p-4 flex items-center justify-between gap-4"
          >
            <div>
              <h3 className="font-semibold text-text-primary">{item.food.name}</h3>
              <p className="text-sm text-text-secondary">₹{unitPrice.toFixed(2)} each</p>
            </div>
            <div className="flex items-center gap-3">
              <div className="flex items-center border border-border rounded-lg">
                <button
                  onClick={() =>
                    item.quantity > 1 ? updateQuantity(item.id, item.quantity - 1) : removeItem(item.id)
                  }
                  className="p-2 hover:bg-gray-100"
                >
                  <Minus className="w-4 h-4" />
                </button>
                <span className="px-3 text-sm font-semibold">{item.quantity}</span>
                <button
                  onClick={() => updateQuantity(item.id, item.quantity + 1)}
                  className="p-2 hover:bg-gray-100"
                >
                  <Plus className="w-4 h-4" />
                </button>
              </div>
              <span className="w-20 text-right font-semibold">
                ₹{(unitPrice * item.quantity).toFixed(2)}
              </span>
              <button onClick={() => removeItem(item.id)} className="text-danger p-1 hover:bg-red-50 rounded">
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
          </div>
          );
        })}
      </div>

      <div className="bg-surface border border-border rounded-xl p-6 h-fit space-y-4">
        <h2 className="text-lg font-bold text-text-primary">Order Summary</h2>
        <div className="space-y-2 text-sm border-b border-border pb-4">
          <div className="flex justify-between">
            <span className="text-text-secondary">Subtotal</span>
            <span className="font-medium">₹{subtotal.toFixed(2)}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-text-secondary">Delivery Fee (if Delivery)</span>
            <span className="font-medium">₹{deliveryFee.toFixed(2)}</span>
          </div>
        </div>
        <div className="flex justify-between text-lg font-bold">
          <span>Estimated Total</span>
          <span>₹{total.toFixed(2)}</span>
        </div>
        <Button
          fullWidth
          onClick={() => navigate(isAuthenticated ? '/checkout' : '/login')}
        >
          {isAuthenticated ? 'Proceed to Checkout' : 'Login to Checkout'}
        </Button>
      </div>
    </div>
  );
};
