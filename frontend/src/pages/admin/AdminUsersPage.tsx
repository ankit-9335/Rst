import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Badge, Button, Input, Spinner } from '../../components/ui';

export const AdminUsersPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState('');
  const [showCreateStaff, setShowCreateStaff] = useState(false);
  const [staffForm, setStaffForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    password: '',
    role: 'DELIVERY_PARTNER',
  });

  const { data: usersPage, isLoading } = useQuery({
    queryKey: ['admin-users', search],
    queryFn: async () => (await api.get(`/admin/users?search=${encodeURIComponent(search)}`)).data.data,
  });

  const toggleActiveMutation = useMutation({
    mutationFn: async ({ id, active }: { id: number; active: boolean }) =>
      api.patch(`/admin/users/${id}/active?active=${active}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin-users'] });
      toast.success('User status updated');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Action failed'),
  });

  const createStaffMutation = useMutation({
    mutationFn: async () => api.post('/admin/staff', staffForm),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin-users'] });
      setShowCreateStaff(false);
      toast.success('Staff account created');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Failed to create staff'),
  });

  const users = usersPage?.content || [];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-2xl font-bold text-text-primary">User Management</h1>
        <div className="flex gap-3">
          <input
            type="text"
            placeholder="Search email or name..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="px-3 py-2 border border-border rounded-lg text-sm bg-surface"
          />
          <Button onClick={() => setShowCreateStaff(!showCreateStaff)}>
            {showCreateStaff ? 'Cancel' : '+ Add Staff'}
          </Button>
        </div>
      </div>

      {showCreateStaff && (
        <div className="bg-surface border border-border rounded-xl p-5 grid grid-cols-1 md:grid-cols-3 gap-4">
          <Input label="First Name" value={staffForm.firstName} onChange={(e) => setStaffForm({ ...staffForm, firstName: e.target.value })} />
          <Input label="Last Name" value={staffForm.lastName} onChange={(e) => setStaffForm({ ...staffForm, lastName: e.target.value })} />
          <Input label="Email" value={staffForm.email} onChange={(e) => setStaffForm({ ...staffForm, email: e.target.value })} />
          <Input label="Phone" value={staffForm.phone} onChange={(e) => setStaffForm({ ...staffForm, phone: e.target.value })} />
          <Input label="Password" type="password" value={staffForm.password} onChange={(e) => setStaffForm({ ...staffForm, password: e.target.value })} />
          <div>
            <label className="block text-sm font-medium mb-1">Role</label>
            <select
              value={staffForm.role}
              onChange={(e) => setStaffForm({ ...staffForm, role: e.target.value })}
              className="w-full px-3 py-2 border border-border rounded-lg text-sm bg-surface"
            >
              <option value="DELIVERY_PARTNER">DELIVERY_PARTNER</option>
              <option value="OWNER">OWNER</option>
              <option value="ADMIN">ADMIN</option>
            </select>
          </div>
          <div className="md:col-span-3">
            <Button onClick={() => createStaffMutation.mutate()} isLoading={createStaffMutation.isPending}>
              Create Staff Account
            </Button>
          </div>
        </div>
      )}

      {isLoading ? (
        <Spinner />
      ) : (
        <div className="bg-surface border border-border rounded-xl overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-gray-50 border-b border-border text-xs uppercase text-text-secondary">
              <tr>
                <th className="px-4 py-3">Name</th>
                <th className="px-4 py-3">Email</th>
                <th className="px-4 py-3">Role</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {users.map((u: any) => {
                const isActive = Boolean(u.active ?? u.isActive);
                return (
                  <tr key={u.id}>
                    <td className="px-4 py-3 font-medium">{u.firstName} {u.lastName}</td>
                    <td className="px-4 py-3">{u.email}</td>
                    <td className="px-4 py-3"><Badge>{u.role}</Badge></td>
                    <td className="px-4 py-3">
                      <Badge variant={isActive ? 'success' : 'danger'}>{isActive ? 'Active' : 'Inactive'}</Badge>
                    </td>
                    <td className="px-4 py-3">
                      <Button
                        size="sm"
                        variant={isActive ? 'danger' : 'outline'}
                        onClick={() => toggleActiveMutation.mutate({ id: u.id, active: !isActive })}
                      >
                        {isActive ? 'Deactivate' : 'Activate'}
                      </Button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};
