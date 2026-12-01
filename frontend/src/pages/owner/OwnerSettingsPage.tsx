import React from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Button, Spinner } from '../../components/ui';

export const OwnerSettingsPage: React.FC = () => {
  const queryClient = useQueryClient();

  const { data: restaurant, isLoading } = useQuery({
    queryKey: ['restaurant'],
    queryFn: async () => (await api.get('/restaurant')).data.data,
  });

  const toggleOpenMutation = useMutation({
    mutationFn: async (open: boolean) => api.patch(`/restaurant/status?open=${open}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['restaurant'] });
      toast.success('Store status updated');
    },
  });

  const toggleOrdersMutation = useMutation({
    mutationFn: async (accepting: boolean) => api.patch(`/restaurant/orders-status?acceptingOrders=${accepting}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['restaurant'] });
      toast.success('Order acceptance updated');
    },
  });

  if (isLoading) return <div className="flex justify-center py-12"><Spinner /></div>;

  const isOpen = Boolean(restaurant?.open ?? restaurant?.isOpen);
  const isAccepting = Boolean(restaurant?.acceptingOrders ?? restaurant?.isAcceptingOrders);

  return (
    <div className="max-w-2xl space-y-6">
      <h1 className="text-2xl font-bold text-text-primary">Restaurant Settings</h1>
      <div className="bg-surface border border-border rounded-xl p-6 space-y-4">
        <h2 className="font-bold text-lg">{restaurant?.name}</h2>
        <p className="text-sm text-text-secondary">{restaurant?.addressLine}, {restaurant?.city}</p>
        <div className="flex items-center justify-between pt-4 border-t border-border">
          <div>
            <p className="font-semibold">Store Open</p>
            <p className="text-xs text-text-secondary">Currently: {isOpen ? 'Open' : 'Closed'}</p>
          </div>
          <Button variant={isOpen ? 'danger' : 'primary'} onClick={() => toggleOpenMutation.mutate(!isOpen)}>
            {isOpen ? 'Close Store' : 'Open Store'}
          </Button>
        </div>
        <div className="flex items-center justify-between pt-4 border-t border-border">
          <div>
            <p className="font-semibold">Accepting Online Orders</p>
            <p className="text-xs text-text-secondary">Currently: {isAccepting ? 'Yes' : 'Paused'}</p>
          </div>
          <Button variant={isAccepting ? 'outline' : 'primary'} onClick={() => toggleOrdersMutation.mutate(!isAccepting)}>
            {isAccepting ? 'Pause Orders' : 'Resume Orders'}
          </Button>
        </div>
      </div>
    </div>
  );
};
