import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { useCart } from '../../hooks/useCart';
import { Button, Input, Spinner } from '../../components/ui';

interface AddressItem {
  id: number;
  label: string;
  recipientName: string;
  phone: string;
  addressLine1: string;
  city: string;
  state: string;
  postalCode: string;
}

export const CheckoutPage: React.FC = () => {
  const { cart, subtotal, clearCart } = useCart();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [orderType, setOrderType] = useState<'DELIVERY' | 'PICKUP'>('DELIVERY');
  const [selectedAddressId, setSelectedAddressId] = useState<number | null>(null);
  const [specialInstructions, setSpecialInstructions] = useState('');
  const [isPlacing, setIsPlacing] = useState(false);

  // Quick add address form state
  const [showAddAddress, setShowAddAddress] = useState(false);
  const [newAddr, setNewAddr] = useState({
    label: 'Home',
    recipientName: '',
    phone: '',
    addressLine1: '',
    city: 'New Delhi',
    state: 'Delhi',
    postalCode: '110001',
  });

  const { data: addresses = [], isLoading: addrLoading } = useQuery<AddressItem[]>({
    queryKey: ['addresses'],
    queryFn: async () => {
      const list = (await api.get('/addresses')).data.data || [];
      if (list.length > 0 && !selectedAddressId) {
        setSelectedAddressId(list[0].id);
      }
      return list;
    },
  });

  const createAddressMutation = useMutation({
    mutationFn: async () => (await api.post('/addresses', { ...newAddr, isDefault: true })).data.data,
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['addresses'] });
      setSelectedAddressId(created.id);
      setShowAddAddress(false);
      toast.success('Address saved');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Failed to save address'),
  });

  const handlePlaceOrder = async () => {
    if (cart.items.length === 0) {
      toast.error('Your cart is empty');
      return;
    }
    if (orderType === 'DELIVERY' && !selectedAddressId) {
      toast.error('Please select or add a delivery address');
      return;
    }

    setIsPlacing(true);
    try {
      // Sync local cart to backend cart cleanly
      await api.delete('/cart');
      for (const item of cart.items) {
        await api.post('/cart/items', {
          foodId: item.food.id,
          quantity: item.quantity,
        });
      }

      // 1. Place order
      const orderRes = await api.post('/orders', {
        orderType,
        addressId: orderType === 'DELIVERY' ? selectedAddressId : null,
        specialInstructions,
      });
      const order = orderRes.data.data;

      // 2. Initiate & verify mock payment in demo mode
      const initRes = await api.post('/payments/initiate', { orderId: order.id });
      const payment = initRes.data.data;

      await api.post('/payments/verify', {
        orderId: order.id,
        razorpayOrderId: payment.razorpayOrderId,
        razorpayPaymentId: 'pay_demo_' + Date.now(),
        razorpaySignature: 'demo_signature_verified',
      });

      clearCart();
      toast.success(`Order ${order.orderNumber} placed & paid!`);
      navigate('/orders');
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Checkout failed');
    } finally {
      setIsPlacing(false);
    }
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <h1 className="text-3xl font-bold text-text-primary">Checkout</h1>

      <div className="bg-surface border border-border rounded-xl p-6 space-y-4">
        <h2 className="font-bold text-lg">Order Type</h2>
        <div className="flex gap-4">
          {(['DELIVERY', 'PICKUP'] as const).map((type) => (
            <button
              key={type}
              onClick={() => setOrderType(type)}
              className={`px-4 py-2 rounded-lg border text-sm font-semibold ${
                orderType === type ? 'border-primary bg-primary/10 text-primary' : 'border-border'
              }`}
            >
              {type}
            </button>
          ))}
        </div>
      </div>

      {orderType === 'DELIVERY' && (
        <div className="bg-surface border border-border rounded-xl p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-bold text-lg">Delivery Address</h2>
            <Button size="sm" variant="outline" onClick={() => setShowAddAddress(!showAddAddress)}>
              {showAddAddress ? 'Cancel' : '+ Add Address'}
            </Button>
          </div>

          {addrLoading ? (
            <Spinner />
          ) : addresses.length === 0 ? (
            <p className="text-sm text-text-secondary">No saved addresses yet. Add one below.</p>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              {addresses.map((addr) => (
                <div
                  key={addr.id}
                  onClick={() => setSelectedAddressId(addr.id)}
                  className={`p-4 rounded-lg border cursor-pointer ${
                    selectedAddressId === addr.id ? 'border-primary bg-primary/5' : 'border-border'
                  }`}
                >
                  <p className="font-bold text-sm">{addr.label} — {addr.recipientName}</p>
                  <p className="text-xs text-text-secondary">{addr.addressLine1}, {addr.city} {addr.postalCode}</p>
                  <p className="text-xs text-text-secondary">{addr.phone}</p>
                </div>
              ))}
            </div>
          )}

          {showAddAddress && (
            <div className="border-t border-border pt-4 grid grid-cols-1 md:grid-cols-2 gap-3">
              <Input
                label="Label (e.g. Home)"
                value={newAddr.label}
                onChange={(e) => setNewAddr({ ...newAddr, label: e.target.value })}
              />
              <Input
                label="Recipient Name"
                value={newAddr.recipientName}
                onChange={(e) => setNewAddr({ ...newAddr, recipientName: e.target.value })}
              />
              <Input
                label="Phone"
                value={newAddr.phone}
                onChange={(e) => setNewAddr({ ...newAddr, phone: e.target.value })}
              />
              <Input
                label="Street Address"
                value={newAddr.addressLine1}
                onChange={(e) => setNewAddr({ ...newAddr, addressLine1: e.target.value })}
              />
              <Input
                label="City"
                value={newAddr.city}
                onChange={(e) => setNewAddr({ ...newAddr, city: e.target.value })}
              />
              <Input
                label="Postal Code"
                value={newAddr.postalCode}
                onChange={(e) => setNewAddr({ ...newAddr, postalCode: e.target.value })}
              />
              <div className="md:col-span-2">
                <Button onClick={() => createAddressMutation.mutate()} isLoading={createAddressMutation.isPending}>
                  Save Address
                </Button>
              </div>
            </div>
          )}
        </div>
      )}

      <div className="bg-surface border border-border rounded-xl p-6 space-y-4">
        <Input
          label="Special Instructions (optional)"
          value={specialInstructions}
          onChange={(e) => setSpecialInstructions(e.target.value)}
          placeholder="e.g. Extra spicy, ring doorbell"
        />
        <div className="flex justify-between font-bold text-lg pt-2">
          <span>Total Payable</span>
          <span>₹{(subtotal + (orderType === 'DELIVERY' ? 40 : 0)).toFixed(2)}</span>
        </div>
        <Button fullWidth size="lg" onClick={handlePlaceOrder} isLoading={isPlacing}>
          Place Order & Pay
        </Button>
      </div>
    </div>
  );
};
