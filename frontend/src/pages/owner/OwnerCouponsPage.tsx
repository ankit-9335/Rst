import React from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Badge, Button, Spinner } from '../../components/ui';

export const OwnerCouponsPage: React.FC = () => {
  const queryClient = useQueryClient();

  const { data: coupons = [], isLoading } = useQuery<any[]>({
    queryKey: ['all-coupons'],
    queryFn: async () => (await api.get('/coupons/all')).data.data || [],
  });

  const toggleMutation = useMutation({
    mutationFn: async ({ id, active }: { id: number; active: boolean }) =>
      api.patch(`/coupons/${id}/active?active=${active}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['all-coupons'] });
      toast.success('Coupon status updated');
    },
  });

  if (isLoading) return <div className="flex justify-center py-12"><Spinner /></div>;

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-text-primary">Coupons & Promotions</h1>
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {coupons.map((c) => {
          const isActive = Boolean(c.active ?? c.isActive);
          return (
            <div key={c.id} className="bg-surface border border-border rounded-xl p-4 flex items-center justify-between">
              <div>
                <p className="font-bold text-primary">{c.code}</p>
                <p className="text-xs text-text-secondary">
                  {c.discountType} ({c.discountValue}) • Min ₹{c.minOrderAmount}
                </p>
              </div>
              <div className="flex items-center gap-3">
                <Badge variant={isActive ? 'success' : 'danger'}>{isActive ? 'Active' : 'Inactive'}</Badge>
                <Button size="sm" variant="outline" onClick={() => toggleMutation.mutate({ id: c.id, active: !isActive })}>
                  {isActive ? 'Disable' : 'Enable'}
                </Button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
