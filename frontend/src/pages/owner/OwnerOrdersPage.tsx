import React from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Badge, Button, Spinner } from '../../components/ui';

export const OwnerOrdersPage: React.FC = () => {
  const queryClient = useQueryClient();

  const { data: orders = [], isLoading } = useQuery<any[]>({
    queryKey: ['restaurant-orders'],
    queryFn: async () => (await api.get('/orders/restaurant')).data.data || [],
  });

  const cancelMutation = useMutation({
    mutationFn: async (orderId: number) => api.patch(`/orders/${orderId}/cancel?reason=Cancelled+by+restaurant`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['restaurant-orders'] });
      toast.success('Order cancelled');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Cannot cancel order'),
  });

  if (isLoading) return <div className="flex justify-center py-12"><Spinner /></div>;

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-text-primary">Restaurant Orders</h1>
      <div className="bg-surface border border-border rounded-xl overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-gray-50 border-b border-border text-xs uppercase text-text-secondary">
            <tr>
              <th className="px-4 py-3">Order #</th>
              <th className="px-4 py-3">Type</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Total</th>
              <th className="px-4 py-3">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {orders.map((o) => (
              <tr key={o.id}>
                <td className="px-4 py-3 font-semibold">{o.orderNumber}</td>
                <td className="px-4 py-3">{o.orderType}</td>
                <td className="px-4 py-3"><Badge>{o.status}</Badge></td>
                <td className="px-4 py-3 font-medium">₹{Number(o.totalAmount).toFixed(2)}</td>
                <td className="px-4 py-3">
                  {['PENDING', 'CONFIRMED', 'PREPARING'].includes(o.status) && (
                    <Button size="sm" variant="danger" onClick={() => cancelMutation.mutate(o.id)}>
                      Cancel
                    </Button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
