import React from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Button, Spinner, Badge } from '../../components/ui';

export const OwnerMenuPage: React.FC = () => {
  const queryClient = useQueryClient();

  const { data: foods = [], isLoading } = useQuery<any[]>({
    queryKey: ['owner-foods'],
    queryFn: async () => (await api.get('/foods?includeInactive=true')).data.data || [],
  });

  const toggleAvailMutation = useMutation({
    mutationFn: async ({ id, available }: { id: number; available: boolean }) =>
      api.patch(`/owner/foods/${id}/availability?available=${available}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['owner-foods'] });
      toast.success('Availability updated');
    },
    onError: () => toast.error('Failed to update availability'),
  });

  if (isLoading) return <div className="flex justify-center py-12"><Spinner /></div>;

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-text-primary">Menu Management</h1>
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {foods.map((food) => {
          const isAvail = Boolean(food.available ?? food.isAvailable);
          return (
            <div key={food.id} className="bg-surface border border-border rounded-xl p-4 flex flex-col justify-between gap-3">
              <div>
                <div className="flex justify-between items-start">
                  <h3 className="font-bold text-text-primary">{food.name}</h3>
                  <Badge variant={isAvail ? 'success' : 'danger'}>{isAvail ? 'In Stock' : 'Out of Stock'}</Badge>
                </div>
                <p className="text-xs text-text-secondary">{food.categoryName} • ₹{food.basePrice}</p>
              </div>
              <Button
                size="sm"
                variant={isAvail ? 'outline' : 'primary'}
                onClick={() => toggleAvailMutation.mutate({ id: food.id, available: !isAvail })}
              >
                {isAvail ? 'Mark Unavailable' : 'Mark Available'}
              </Button>
            </div>
          );
        })}
      </div>
    </div>
  );
};
