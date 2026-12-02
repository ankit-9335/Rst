import React from 'react';
import { Link } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Badge, Button, Spinner } from '../../components/ui';

interface OrderItemSummary {
  id: number;
  foodName?: string;
  foodNameSnapshot?: string;
  quantity: number;
  itemTotal: number;
}

interface OrderSummary {
  id: number;
  orderNumber: string;
  status: string;
  orderType: string;
  totalAmount: number;
  placedAt: string;
  items?: OrderItemSummary[];
}

export const CustomerOrdersPage: React.FC = () => {
  const queryClient = useQueryClient();

  const { data: orders = [], isLoading } = useQuery<OrderSummary[]>({
    queryKey: ['my-orders'],
    queryFn: async () => (await api.get('/orders/my')).data.data || [],
    refetchInterval: 15000,
  });

  const cancelMutation = useMutation({
    mutationFn: async (orderId: number) => api.patch(`/orders/${orderId}/cancel?reason=Cancelled+by+customer`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['my-orders'] });
      toast.success('Order cancelled');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Cannot cancel order'),
  });

  if (isLoading) {
    return (
      <div className="flex justify-center py-12">
        <Spinner />
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <h1 className="text-3xl font-bold text-text-primary">My Orders</h1>

      {orders.length === 0 ? (
        <div className="bg-surface border border-border rounded-xl p-10 text-center text-text-secondary">
          You haven't placed any orders yet.
        </div>
      ) : (
        <div className="space-y-4">
          {orders.map((order) => (
            <div key={order.id} className="bg-surface border border-border rounded-xl p-5 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <Link to={`/orders/${order.id}`} className="font-bold text-primary hover:underline">
                    {order.orderNumber}
                  </Link>
                  <span className="ml-3 text-xs text-text-secondary">{order.orderType}</span>
                </div>
                <div className="flex items-center gap-3">
                  <Badge variant={order.status === 'DELIVERED' ? 'success' : order.status === 'CANCELLED' ? 'danger' : 'warning'}>
                    {order.status}
                  </Badge>
                  <span className="font-bold text-text-primary">₹{Number(order.totalAmount).toFixed(2)}</span>
                </div>
              </div>
              {order.items && order.items.length > 0 && (
                <div className="text-sm text-text-secondary border-t border-border pt-2">
                  {order.items.map((item) => (
                    <div key={item.id} className="flex justify-between">
                      <span>{item.quantity}x {item.foodName ?? item.foodNameSnapshot}</span>
                      <span>₹{Number(item.itemTotal).toFixed(2)}</span>
                    </div>
                  ))}
                </div>
              )}
              {order.status === 'PENDING' && (
                <div className="pt-2 flex justify-end">
                  <Button
                    size="sm"
                    variant="danger"
                    onClick={() => cancelMutation.mutate(order.id)}
                    isLoading={cancelMutation.isPending}
                  >
                    Cancel Order
                  </Button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
