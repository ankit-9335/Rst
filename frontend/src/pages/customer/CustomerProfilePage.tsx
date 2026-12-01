import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { useAuth } from '../../hooks/useAuth';
import { Button, Input } from '../../components/ui';

export const CustomerProfilePage: React.FC = () => {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const [firstName, setFirstName] = useState(user?.firstName || '');
  const [lastName, setLastName] = useState(user?.lastName || '');
  const [phone, setPhone] = useState(user?.phone || '');

  const { data: addresses = [] } = useQuery<any[]>({
    queryKey: ['addresses'],
    queryFn: async () => (await api.get('/addresses')).data.data || [],
  });

  const updateProfileMutation = useMutation({
    mutationFn: async () => api.put('/users/profile', { firstName, lastName, phone }),
    onSuccess: () => toast.success('Profile updated'),
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Update failed'),
  });

  const deleteAddrMutation = useMutation({
    mutationFn: async (id: number) => api.delete(`/addresses/${id}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['addresses'] });
      toast.success('Address deleted');
    },
  });

  return (
    <div className="max-w-3xl mx-auto space-y-8">
      <div className="bg-surface border border-border rounded-xl p-6 space-y-4">
        <h1 className="text-2xl font-bold text-text-primary">My Profile</h1>
        <p className="text-sm text-text-secondary">Email: {user?.email} ({user?.role})</p>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <Input label="First Name" value={firstName} onChange={(e) => setFirstName(e.target.value)} />
          <Input label="Last Name" value={lastName} onChange={(e) => setLastName(e.target.value)} />
          <Input label="Phone" value={phone} onChange={(e) => setPhone(e.target.value)} />
        </div>
        <Button onClick={() => updateProfileMutation.mutate()} isLoading={updateProfileMutation.isPending}>
          Save Profile
        </Button>
      </div>

      <div className="bg-surface border border-border rounded-xl p-6 space-y-4">
        <h2 className="text-xl font-bold text-text-primary">Saved Addresses</h2>
        {addresses.length === 0 ? (
          <p className="text-sm text-text-secondary">No saved addresses.</p>
        ) : (
          <div className="space-y-3">
            {addresses.map((a) => (
              <div key={a.id} className="flex items-center justify-between border border-border rounded-lg p-3">
                <div>
                  <p className="font-semibold text-sm">{a.label} — {a.recipientName}</p>
                  <p className="text-xs text-text-secondary">{a.addressLine1}, {a.city} {a.postalCode}</p>
                </div>
                <Button size="sm" variant="danger" onClick={() => deleteAddrMutation.mutate(a.id)}>
                  Delete
                </Button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
