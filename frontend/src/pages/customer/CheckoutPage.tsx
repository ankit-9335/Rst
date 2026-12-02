import React, { useEffect, useState } from 'react';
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
  const [couponInput, setCouponInput] = useState('');
  const [appliedCoupon, setAppliedCoupon] = useState<{ code: string; discountAmount: number } | null>(null);
  const [isPlacing, setIsPlacing] = useState(false);

  // Quick add address form state
  const [showAddAddress, setShowAddAddress] = useState(false);
  const [newAddr, setNewAddr] = useState({
    label: 'Home',
    recipientName: '',
    phone: '',
    addressLine1: '',
    city: '',
    state: '',
    postalCode: '',
  });

  const { data: restaurant } = useQuery({
    queryKey: ['restaurant'],
    queryFn: async () => (await api.get('/restaurant')).data.data,
  });

  const baseDeliveryFee = Number(restaurant?.baseDeliveryFee ?? 0);
  const deliveryFee = orderType === 'DELIVERY' ? baseDeliveryFee : 0;
  const discount = appliedCoupon?.discountAmount || 0;
  const totalPayable = Math.max(0, subtotal - discount) + deliveryFee;

  const { data: addresses = [], isLoading: addrLoading } = useQuery<AddressItem[]>({
    queryKey: ['addresses'],
    queryFn: async () => (await api.get('/addresses')).data.data || [],
  });

  useEffect(() => {
    if (addresses.length > 0 && !selectedAddressId) {
      setSelectedAddressId(addresses[0].id);
    }
  }, [addresses, selectedAddressId]);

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

  const handleSaveAddress = () => {
    if (!newAddr.recipientName.trim() || !newAddr.addressLine1.trim() || !newAddr.city.trim()) {
      toast.error('Recipient name, street address, and city are required');
      return;
    }
    if (!/^\+?[0-9\s-]{10,15}$/.test(newAddr.phone.trim())) {
      toast.error('Please enter a valid 10-digit phone number');
      return;
    }
    if (!/^[0-9]{6}$/.test(newAddr.postalCode.trim())) {
      toast.error('Please enter a valid 6-digit PIN code');
      return;
    }
    createAddressMutation.mutate();
  };

  const handleApplyCoupon = async () => {
    if (!couponInput.trim()) return;
    try {
      const res = await api.post(`/coupons/validate?code=${encodeURIComponent(couponInput.trim())}&subtotal=${subtotal}`);
      const data = res.data.data;
      if (data?.valid) {
        setAppliedCoupon({ code: data.code, discountAmount: Number(data.discountAmount || 0) });
        toast.success(`Coupon ${data.code} applied (-₹${Number(data.discountAmount || 0).toFixed(2)})`);
      } else {
        setAppliedCoupon(null);
        toast.error(data?.message || 'Invalid coupon');
      }
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Could not validate coupon');
    }
  };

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
      // 1. Place order directly from authoritative backend cart
      const orderRes = await api.post('/orders', {
        orderType,
        addressId: orderType === 'DELIVERY' ? selectedAddressId : null,
        couponCode: appliedCoupon?.code || null,
        specialInstructions,
      });
      const order = orderRes.data.data;
      clearCart();

      // 2. Initiate Razorpay payment
      const initRes = await api.post('/payments/initiate', { orderId: order.id });
      const payment = initRes.data.data;

      if ((import.meta.env.DEV || import.meta.env.VITE_ALLOW_MOCK_PAYMENTS === 'true') && payment?.razorpayOrderId?.startsWith('order_mock_')) {
        await api.post('/payments/verify', {
          orderId: order.id,
          razorpayOrderId: payment.razorpayOrderId,
          razorpayPaymentId: 'pay_mock_' + Date.now(),
          razorpaySignature: 'mock_signature',
        });
        toast.success(`Order ${order.orderNumber} placed & paid!`);
        navigate(`/orders/${order.id}`);
        return;
      }

      const RazorpayCtor = (window as any).Razorpay;
      if (!RazorpayCtor || !payment?.razorpayKeyId) {
        toast.error('Payment gateway unavailable. You can complete payment from your order page.');
        navigate(`/orders/${order.id}`);
        return;
      }

      const rzp = new RazorpayCtor({
        key: payment.razorpayKeyId,
        amount: Math.round(Number(payment.amount) * 100),
        currency: payment.currency || 'INR',
        name: 'DALCHINI — The Taste of India',
        description: `Order ${order.orderNumber}`,
        order_id: payment.razorpayOrderId,
        handler: async (rzpResponse: any) => {
          try {
            await api.post('/payments/verify', {
              orderId: order.id,
              razorpayOrderId: rzpResponse.razorpay_order_id,
              razorpayPaymentId: rzpResponse.razorpay_payment_id,
              razorpaySignature: rzpResponse.razorpay_signature,
            });
            toast.success(`Order ${order.orderNumber} placed & paid!`);
            navigate(`/orders/${order.id}`);
          } catch (verifyErr: any) {
            toast.error(verifyErr?.response?.data?.message || 'Payment verification failed');
            navigate(`/orders/${order.id}`);
          } finally {
            setIsPlacing(false);
          }
        },
        modal: {
          ondismiss: () => {
            toast.error('Payment window closed. Complete payment from your order details.');
            setIsPlacing(false);
            navigate(`/orders/${order.id}`);
          },
        },
      });
      rzp.on('payment.failed', (resp: any) => {
        toast.error(resp?.error?.description || 'Payment failed');
        setIsPlacing(false);
        navigate(`/orders/${order.id}`);
      });
      rzp.open();
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Checkout failed');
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
              type="button"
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
                <button
                  key={addr.id}
                  type="button"
                  aria-pressed={selectedAddressId === addr.id}
                  onClick={() => setSelectedAddressId(addr.id)}
                  className={`p-4 rounded-lg border text-left transition-colors focus:outline-none focus:ring-2 focus:ring-primary/40 ${
                    selectedAddressId === addr.id ? 'border-primary bg-primary/5' : 'border-border hover:border-primary/40'
                  }`}
                >
                  <p className="font-bold text-sm">{addr.label} — {addr.recipientName}</p>
                  <p className="text-xs text-text-secondary">{addr.addressLine1}, {addr.city} {addr.postalCode}</p>
                  <p className="text-xs text-text-secondary">{addr.phone}</p>
                </button>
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
                label="Recipient Name *"
                value={newAddr.recipientName}
                onChange={(e) => setNewAddr({ ...newAddr, recipientName: e.target.value })}
              />
              <Input
                label="Phone *"
                value={newAddr.phone}
                onChange={(e) => setNewAddr({ ...newAddr, phone: e.target.value })}
              />
              <Input
                label="Street Address *"
                value={newAddr.addressLine1}
                onChange={(e) => setNewAddr({ ...newAddr, addressLine1: e.target.value })}
              />
              <Input
                label="City *"
                placeholder="e.g. Prayagraj"
                value={newAddr.city}
                onChange={(e) => setNewAddr({ ...newAddr, city: e.target.value })}
              />
              <Input
                label="State"
                placeholder="e.g. Uttar Pradesh"
                value={newAddr.state}
                onChange={(e) => setNewAddr({ ...newAddr, state: e.target.value })}
              />
              <Input
                label="Postal Code *"
                placeholder="e.g. 211008"
                value={newAddr.postalCode}
                onChange={(e) => setNewAddr({ ...newAddr, postalCode: e.target.value })}
              />
              <div className="md:col-span-2">
                <Button onClick={handleSaveAddress} isLoading={createAddressMutation.isPending}>
                  Save Address
                </Button>
              </div>
            </div>
          )}
        </div>
      )}

      <div className="bg-surface border border-border rounded-xl p-6 space-y-4">
        <div className="flex gap-2 items-end">
          <div className="flex-1">
            <Input
              label="Promo / Coupon Code"
              value={couponInput}
              onChange={(e) => setCouponInput(e.target.value.toUpperCase())}
              placeholder="e.g. DALCHINI20"
            />
          </div>
          <Button type="button" variant="outline" onClick={handleApplyCoupon}>
            Apply
          </Button>
          {appliedCoupon && (
            <Button
              type="button"
              variant="outline"
              onClick={() => {
                setAppliedCoupon(null);
                setCouponInput('');
              }}
            >
              Remove
            </Button>
          )}
        </div>

        <Input
          label="Special Instructions (optional)"
          value={specialInstructions}
          onChange={(e) => setSpecialInstructions(e.target.value)}
          placeholder="e.g. Extra spicy, ring doorbell"
        />

        <div className="space-y-1.5 text-sm border-t border-border pt-3">
          <div className="flex justify-between text-text-secondary">
            <span>Subtotal</span>
            <span>₹{subtotal.toFixed(2)}</span>
          </div>
          {discount > 0 && (
            <div className="flex justify-between text-emerald-700 font-medium">
              <span>Coupon ({appliedCoupon?.code})</span>
              <span>-₹{discount.toFixed(2)}</span>
            </div>
          )}
          <div className="flex justify-between text-text-secondary">
            <span>Delivery Fee</span>
            <span>₹{deliveryFee.toFixed(2)}</span>
          </div>
        </div>

        <div className="flex justify-between font-bold text-lg pt-1">
          <span>Total Payable</span>
          <span>₹{totalPayable.toFixed(2)}</span>
        </div>
        <Button fullWidth size="lg" onClick={handlePlaceOrder} isLoading={isPlacing}>
          Place Order & Pay
        </Button>
      </div>
    </div>
  );
};
