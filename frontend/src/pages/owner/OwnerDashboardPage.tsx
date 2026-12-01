import React from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Badge, Button, Spinner } from '../../components/ui';

export const OwnerDashboardPage: React.FC = () => {
  const queryClient = useQueryClient();

  const { data: overview, isLoading: overviewLoading } = useQuery({
    queryKey: ['owner-overview'],
    queryFn: async () => (await api.get('/owner/overview')).data.data,
    refetchInterval: 15000,
  });

  const { data: board, isLoading: boardLoading } = useQuery({
    queryKey: ['owner-live-board'],
    queryFn: async () => (await api.get('/owner/live-board')).data.data,
    refetchInterval: 10000,
  });

  const statusMutation = useMutation({
    mutationFn: async ({ orderId, status }: { orderId: number; status: string }) =>
      api.patch(`/orders/${orderId}/status`, { status }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['owner-live-board'] });
      queryClient.invalidateQueries({ queryKey: ['owner-overview'] });
      toast.success('Order status updated');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Status update failed'),
  });

  if (overviewLoading || boardLoading) {
    return (
      <div className="flex justify-center py-12">
        <Spinner />
      </div>
    );
  }

  const columns: { title: string; items: any[]; nextStatus?: string; nextLabel?: string }[] = [
    { title: 'Pending', items: board?.pendingOrders || [], nextStatus: 'CONFIRMED', nextLabel: 'Confirm' },
    { title: 'Confirmed', items: board?.confirmedOrders || [], nextStatus: 'PREPARING', nextLabel: 'Start Preparing' },
    { title: 'Preparing', items: board?.preparingOrders || [], nextStatus: 'READY_FOR_PICKUP', nextLabel: 'Mark Ready' },
    { title: 'Ready / Out', items: [...(board?.readyOrders || []), ...(board?.outForDeliveryOrders || [])] },
  ];

  return (
    <div className="space-y-8">
      <h1 className="text-3xl font-bold text-text-primary">Owner Kitchen Dashboard</h1>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-surface border border-border rounded-xl p-5">
          <p className="text-xs text-text-secondary uppercase">Today's Revenue</p>
          <p className="text-2xl font-bold text-primary mt-1">₹{Number(overview?.todayRevenue || 0).toFixed(2)}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-5">
          <p className="text-xs text-text-secondary uppercase">Active Orders</p>
          <p className="text-2xl font-bold text-text-primary mt-1">{overview?.activeOrdersCount || 0}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-5">
          <p className="text-xs text-text-secondary uppercase">Delivered Today</p>
          <p className="text-2xl font-bold text-green-600 mt-1">{overview?.todayDeliveredCount || 0}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-5">
          <p className="text-xs text-text-secondary uppercase">Avg Order Value</p>
          <p className="text-2xl font-bold text-text-primary mt-1">₹{Number(overview?.averageOrderValue || 0).toFixed(2)}</p>
        </div>
      </div>

      <div>
        <h2 className="text-xl font-bold text-text-primary mb-4">Live Kitchen Board</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
          {columns.map((col) => (
            <div key={col.title} className="bg-surface border border-border rounded-xl p-4 space-y-3">
              <div className="flex items-center justify-between border-b border-border pb-2">
                <h3 className="font-bold text-sm">{col.title}</h3>
                <Badge>{col.items.length}</Badge>
              </div>
              {col.items.length === 0 ? (
                <p className="text-xs text-text-secondary py-4 text-center">No orders</p>
              ) : (
                col.items.map((o: any) => (
                  <div key={o.id} className="border border-border rounded-lg p-3 space-y-2 bg-background">
                    <div className="flex justify-between text-xs font-bold">
                      <span>{o.orderNumber}</span>
                      <span>₹{Number(o.totalAmount).toFixed(0)}</span>
                    </div>
                    <p className="text-xs text-text-secondary">{o.orderType} • {o.status}</p>
                    {col.nextStatus && (
                      <Button
                        size="sm"
                        fullWidth
                        onClick={() => statusMutation.mutate({ orderId: o.id, status: col.nextStatus! })}
                      >
                        {col.nextLabel}
                      </Button>
                    )}
                  </div>
                ))
              )}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
