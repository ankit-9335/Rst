import React, { useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, CreditCard, MapPin, RefreshCw } from 'lucide-react';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Badge, Button, Spinner } from '../../components/ui';

export const OrderDetailsPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const queryClient = useQueryClient();
  const [isPaying, setIsPaying] = useState(false);

  const { data: order, isLoading, isError, refetch } = useQuery({
    queryKey: ['order-detail', id],
    queryFn: async () => (await api.get(`/orders/${id}`)).data.data,
    enabled: Boolean(id),
  });

  const { data: payment } = useQuery({
    queryKey: ['order-payment', id],
    queryFn: async () => {
      try {
        return (await api.get(`/payments/order/${id}`)).data.data;
      } catch {
        return null;
      }
    },
    enabled: Boolean(id),
  });

  const handleRetryPayment = async () => {
    if (!order) return;
    setIsPaying(true);
    try {
      const initRes = await api.post('/payments/initiate', { orderId: order.id });
      const payData = initRes.data.data;

      if ((import.meta.env.DEV || import.meta.env.VITE_ALLOW_MOCK_PAYMENTS === 'true') && payData?.razorpayOrderId?.startsWith('order_mock_')) {
        await api.post('/payments/verify', {
          orderId: order.id,
          razorpayOrderId: payData.razorpayOrderId,
          razorpayPaymentId: 'pay_mock_' + Date.now(),
          razorpaySignature: 'mock_signature',
        });
        toast.success(`Payment completed for ${order.orderNumber}!`);
        queryClient.invalidateQueries({ queryKey: ['order-detail', id] });
        queryClient.invalidateQueries({ queryKey: ['order-payment', id] });
        setIsPaying(false);
        return;
      }

      const RazorpayCtor = (window as any).Razorpay;
      if (!RazorpayCtor || !payData?.razorpayKeyId) {
        toast.error('Payment gateway is not configured or failed to load.');
        setIsPaying(false);
        return;
      }

      const rzp = new RazorpayCtor({
        key: payData.razorpayKeyId,
        amount: Math.round(Number(payData.amount) * 100),
        currency: payData.currency || 'INR',
        name: 'DALCHINI — The Taste of India',
        description: `Order ${order.orderNumber}`,
        order_id: payData.razorpayOrderId,
        handler: async (rzpResponse: any) => {
          try {
            await api.post('/payments/verify', {
              orderId: order.id,
              razorpayOrderId: rzpResponse.razorpay_order_id,
              razorpayPaymentId: rzpResponse.razorpay_payment_id,
              razorpaySignature: rzpResponse.razorpay_signature,
            });
            toast.success('Payment verified and order confirmed!');
            queryClient.invalidateQueries({ queryKey: ['order-detail', id] });
            queryClient.invalidateQueries({ queryKey: ['order-payment', id] });
          } catch (err: any) {
            toast.error(err?.response?.data?.message || 'Payment verification failed');
          } finally {
            setIsPaying(false);
          }
        },
        modal: {
          ondismiss: () => {
            toast.error('Payment dismissed');
            setIsPaying(false);
          },
        },
      });
      rzp.on('payment.failed', (resp: any) => {
        toast.error(resp?.error?.description || 'Payment failed');
        setIsPaying(false);
      });
      rzp.open();
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Could not initiate payment');
      setIsPaying(false);
    }
  };

  if (isLoading) {
    return (
      <div className="flex justify-center py-16">
        <Spinner />
      </div>
    );
  }

  if (isError || !order) {
    return (
      <div className="max-w-2xl mx-auto bg-surface border border-border rounded-xl p-8 text-center space-y-4">
        <p className="text-text-secondary">Order not found or you do not have permission to view it.</p>
        <div className="flex justify-center gap-3">
          <Button variant="outline" size="sm" onClick={() => refetch()}>
            <RefreshCw className="w-4 h-4 mr-1.5" /> Retry
          </Button>
          <Link to="/orders">
            <Button size="sm">Back to My Orders</Button>
          </Link>
        </div>
      </div>
    );
  }

  let parsedAddr: any = null;
  if (order.deliveryAddressSnapshot) {
    try {
      parsedAddr = JSON.parse(order.deliveryAddressSnapshot);
    } catch {
      parsedAddr = null;
    }
  }

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <div className="flex items-center justify-between gap-4">
        <Link to="/orders" className="inline-flex items-center gap-1.5 text-sm font-medium text-primary hover:underline">
          <ArrowLeft className="w-4 h-4" /> Back to My Orders
        </Link>
        <Badge variant={order.status === 'DELIVERED' ? 'success' : order.status === 'CANCELLED' ? 'danger' : 'warning'}>
          {order.status}
        </Badge>
      </div>

      <div className="bg-surface border border-border rounded-2xl p-6 space-y-5">
        <div className="flex flex-wrap justify-between items-start gap-3 border-b border-border pb-4">
          <div>
            <h1 className="text-2xl font-bold text-text-primary">{order.orderNumber}</h1>
            <p className="text-xs text-text-secondary mt-1">
              {order.orderType} • Placed {order.placedAt ? new Date(order.placedAt).toLocaleString() : ''}
            </p>
          </div>
          <div className="text-right">
            <p className="text-xs text-text-secondary">Payment Status</p>
            <Badge variant={payment?.status === 'CAPTURED' ? 'success' : 'warning'}>
              {payment?.status || 'PENDING'}
            </Badge>
          </div>
        </div>

        {/* Items */}
        <div className="space-y-2.5">
          <h2 className="font-bold text-sm text-text-primary">Order Items</h2>
          {(order.items || []).map((item: any) => (
            <div key={item.id} className="flex justify-between text-sm text-text-secondary">
              <span>
                {item.quantity}x {item.foodName ?? item.foodNameSnapshot}
                {item.variantName ? ` (${item.variantName})` : ''}
              </span>
              <span className="font-medium text-text-primary">₹{Number(item.itemTotal || 0).toFixed(2)}</span>
            </div>
          ))}
        </div>

        {/* Price Breakdown */}
        <div className="border-t border-border pt-4 space-y-1.5 text-sm">
          <div className="flex justify-between text-text-secondary">
            <span>Subtotal</span>
            <span>₹{Number(order.subtotal || 0).toFixed(2)}</span>
          </div>
          {Number(order.discountAmount || 0) > 0 && (
            <div className="flex justify-between text-emerald-700">
              <span>Discount {order.couponCode ? `(${order.couponCode})` : ''}</span>
              <span>-₹{Number(order.discountAmount).toFixed(2)}</span>
            </div>
          )}
          <div className="flex justify-between text-text-secondary">
            <span>Delivery Fee</span>
            <span>₹{Number(order.deliveryFee || 0).toFixed(2)}</span>
          </div>
          <div className="flex justify-between text-text-secondary text-xs">
            <span>Incl. Taxes</span>
            <span>₹{Number(order.taxAmount || 0).toFixed(2)}</span>
          </div>
          <div className="flex justify-between font-bold text-lg text-text-primary pt-2 border-t border-border">
            <span>Total</span>
            <span>₹{Number(order.totalAmount || 0).toFixed(2)}</span>
          </div>
        </div>

        {/* Delivery Address */}
        {parsedAddr && (
          <div className="border-t border-border pt-4 text-sm text-text-secondary flex items-start gap-2">
            <MapPin className="w-4 h-4 text-primary shrink-0 mt-0.5" />
            <div>
              <p className="font-semibold text-text-primary">{parsedAddr.label || 'Delivery Address'} — {parsedAddr.recipientName}</p>
              <p>{parsedAddr.addressLine1}, {parsedAddr.city} {parsedAddr.postalCode}</p>
              {parsedAddr.phone && <p>{parsedAddr.phone}</p>}
            </div>
          </div>
        )}

        {/* Retry Payment for PENDING orders */}
        {order.status === 'PENDING' && payment?.status !== 'CAPTURED' && (
          <div className="border-t border-border pt-4 flex justify-end">
            <Button onClick={handleRetryPayment} isLoading={isPaying} className="gap-2">
              <CreditCard className="w-4 h-4" /> Complete / Retry Payment
            </Button>
          </div>
        )}
      </div>
    </div>
  );
};
