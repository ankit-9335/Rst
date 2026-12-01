import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import { Plus, Trash2, X } from 'lucide-react';
import api from '../../lib/axios';
import { Badge, Button, Spinner } from '../../components/ui';

export const OwnerCouponsPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [showForm, setShowForm] = useState(false);
  const [code, setCode] = useState('');
  const [description, setDescription] = useState('');
  const [discountType, setDiscountType] = useState<'PERCENTAGE' | 'FLAT'>('PERCENTAGE');
  const [discountValue, setDiscountValue] = useState('');
  const [minOrderAmount, setMinOrderAmount] = useState('199');
  const [maxDiscountAmount, setMaxDiscountAmount] = useState('');
  const [validUntil, setValidUntil] = useState(() => {
    const d = new Date();
    d.setMonth(d.getMonth() + 3);
    return d.toISOString().slice(0, 10);
  });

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
    onError: () => toast.error('Failed to update coupon'),
  });

  const createMutation = useMutation({
    mutationFn: async () => {
      const nowIso = new Date().toISOString().slice(0, 19);
      const untilIso = `${validUntil}T23:59:59`;
      return api.post('/coupons', {
        code: code.trim().toUpperCase(),
        description: description.trim(),
        discountType,
        discountValue: Number(discountValue),
        minOrderAmount: Number(minOrderAmount || 0),
        maxDiscountAmount: maxDiscountAmount ? Number(maxDiscountAmount) : null,
        perUserLimit: 5,
        validFrom: nowIso,
        validUntil: untilIso,
        isActive: true,
        active: true,
      });
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['all-coupons'] });
      toast.success('Coupon created');
      setCode('');
      setDescription('');
      setDiscountValue('');
      setMaxDiscountAmount('');
      setShowForm(false);
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Failed to create coupon'),
  });

  const deleteMutation = useMutation({
    mutationFn: async (id: number) => api.delete(`/coupons/${id}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['all-coupons'] });
      toast.success('Coupon deleted');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Failed to delete coupon'),
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!code.trim() || !discountValue || Number(discountValue) <= 0) {
      toast.error('Please enter a valid coupon code and discount value');
      return;
    }
    createMutation.mutate();
  };

  if (isLoading) return <div className="flex justify-center py-12"><Spinner /></div>;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-bold text-text-primary">Coupons & Promotions</h1>
        <Button size="sm" onClick={() => setShowForm((p) => !p)}>
          {showForm ? (
            <>
              <X className="w-4 h-4 mr-1.5" /> Close
            </>
          ) : (
            <>
              <Plus className="w-4 h-4 mr-1.5" /> Create Coupon
            </>
          )}
        </Button>
      </div>

      {showForm && (
        <form onSubmit={handleSubmit} className="bg-surface border border-border rounded-xl p-5 space-y-4 shadow-sm">
          <h2 className="text-lg font-bold text-text-primary">Add New Coupon</h2>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Coupon Code *</label>
              <input
                type="text"
                required
                value={code}
                onChange={(e) => setCode(e.target.value.toUpperCase())}
                placeholder="DALCHINI20"
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary uppercase"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Discount Type *</label>
              <select
                value={discountType}
                onChange={(e) => setDiscountType(e.target.value as 'PERCENTAGE' | 'FLAT')}
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary"
              >
                <option value="PERCENTAGE">Percentage (%)</option>
                <option value="FLAT">Flat Amount (₹)</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">
                Discount Value ({discountType === 'PERCENTAGE' ? '%' : '₹'}) *
              </label>
              <input
                type="number"
                required
                min="1"
                step="0.01"
                value={discountValue}
                onChange={(e) => setDiscountValue(e.target.value)}
                placeholder={discountType === 'PERCENTAGE' ? '20' : '100'}
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Min Order Amount (₹)</label>
              <input
                type="number"
                min="0"
                value={minOrderAmount}
                onChange={(e) => setMinOrderAmount(e.target.value)}
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Max Discount Cap (₹ opt)</label>
              <input
                type="number"
                min="0"
                value={maxDiscountAmount}
                onChange={(e) => setMaxDiscountAmount(e.target.value)}
                placeholder="150"
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Valid Until *</label>
              <input
                type="date"
                required
                value={validUntil}
                onChange={(e) => setValidUntil(e.target.value)}
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-text-secondary mb-1">Description</label>
            <input
              type="text"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="20% off on weekend family orders above ₹199"
              className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary"
            />
          </div>

          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" size="sm" onClick={() => setShowForm(false)}>
              Cancel
            </Button>
            <Button type="submit" size="sm" disabled={createMutation.isPending}>
              {createMutation.isPending ? 'Creating...' : 'Save Coupon'}
            </Button>
          </div>
        </form>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {coupons.map((c) => {
          const isActive = Boolean(c.active ?? c.isActive);
          return (
            <div key={c.id} className="bg-surface border border-border rounded-xl p-4 flex items-center justify-between gap-3">
              <div>
                <p className="font-bold text-primary">{c.code}</p>
                <p className="text-xs text-text-secondary">
                  {c.discountType === 'PERCENTAGE' ? `${c.discountValue}% OFF` : `₹${c.discountValue} OFF`} • Min ₹{c.minOrderAmount}
                </p>
                {c.description && <p className="text-xs text-text-secondary/80 mt-0.5">{c.description}</p>}
              </div>
              <div className="flex items-center gap-2 shrink-0">
                <Badge variant={isActive ? 'success' : 'danger'}>{isActive ? 'Active' : 'Inactive'}</Badge>
                <Button size="sm" variant="outline" onClick={() => toggleMutation.mutate({ id: c.id, active: !isActive })}>
                  {isActive ? 'Disable' : 'Enable'}
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  className="text-red-600 border-red-200 hover:bg-red-50"
                  title="Delete coupon"
                  onClick={() => {
                    if (window.confirm(`Delete coupon "${c.code}"?`)) {
                      deleteMutation.mutate(c.id);
                    }
                  }}
                >
                  <Trash2 className="w-4 h-4" />
                </Button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
