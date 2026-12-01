import React from 'react';
import { useQuery } from '@tanstack/react-query';
import api from '../../lib/axios';
import { Badge, Spinner } from '../../components/ui';

export const DeliveryHistoryPage: React.FC = () => {
  const { data: history = [], isLoading } = useQuery<any[]>({
    queryKey: ['delivery-history'],
    queryFn: async () => (await api.get('/delivery/history')).data.data || [],
  });

  if (isLoading) return <div className="flex justify-center py-12"><Spinner /></div>;

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-text-primary">Delivery History</h1>
      {history.length === 0 ? (
        <div className="bg-surface border border-border rounded-xl p-8 text-center text-text-secondary">
          No deliveries yet.
        </div>
      ) : (
        <div className="space-y-3">
          {history.map((item) => (
            <div key={item.id} className="bg-surface border border-border rounded-xl p-4 flex justify-between items-center">
              <div>
                <p className="font-bold">{item.orderNumber}</p>
                <p className="text-xs text-text-secondary">{item.deliveryAddressSnapshot}</p>
              </div>
              <Badge>{item.assignmentStatus ?? item.status}</Badge>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
