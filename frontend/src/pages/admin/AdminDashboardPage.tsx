import React from 'react';
import { useQuery } from '@tanstack/react-query';
import api from '../../lib/axios';
import { Spinner } from '../../components/ui';

export const AdminDashboardPage: React.FC = () => {
  const { data: stats, isLoading } = useQuery({
    queryKey: ['admin-stats'],
    queryFn: async () => (await api.get('/admin/stats')).data.data,
  });

  if (isLoading) return <div className="flex justify-center py-12"><Spinner /></div>;

  return (
    <div className="space-y-8">
      <h1 className="text-3xl font-bold text-text-primary">Admin Platform Overview</h1>
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-surface border border-border rounded-xl p-5">
          <p className="text-xs text-text-secondary uppercase">Total Users</p>
          <p className="text-2xl font-bold mt-1">{stats?.totalUsers || 0}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-5">
          <p className="text-xs text-text-secondary uppercase">Total Orders</p>
          <p className="text-2xl font-bold mt-1">{stats?.totalOrders || 0}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-5">
          <p className="text-xs text-text-secondary uppercase">Total Revenue</p>
          <p className="text-2xl font-bold text-primary mt-1">₹{Number(stats?.totalRevenue || 0).toFixed(2)}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-5">
          <p className="text-xs text-text-secondary uppercase">Delivery Partners</p>
          <p className="text-2xl font-bold mt-1">{stats?.totalDeliveryPartners || 0}</p>
        </div>
      </div>
    </div>
  );
};
