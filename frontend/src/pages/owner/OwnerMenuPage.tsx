import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import { Plus, Trash2, X } from 'lucide-react';
import api from '../../lib/axios';
import { Button, Spinner, Badge } from '../../components/ui';

interface CategoryItem {
  id: number;
  name: string;
}

export const OwnerMenuPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [showAddForm, setShowAddForm] = useState(false);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [basePrice, setBasePrice] = useState('');
  const [discountPercent, setDiscountPercent] = useState('0');
  const [categoryId, setCategoryId] = useState('');
  const [vegetarian, setVegetarian] = useState(true);
  const [prepTime, setPrepTime] = useState('15');

  const { data: foods = [], isLoading } = useQuery<any[]>({
    queryKey: ['owner-foods'],
    queryFn: async () => (await api.get('/foods?includeInactive=true')).data.data || [],
  });

  const { data: categories = [] } = useQuery<CategoryItem[]>({
    queryKey: ['categories'],
    queryFn: async () => (await api.get('/categories')).data.data || [],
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

  const createFoodMutation = useMutation({
    mutationFn: async () => {
      const selectedCatId = categoryId ? Number(categoryId) : categories[0]?.id;
      return api.post('/foods', {
        name: name.trim(),
        description: description.trim(),
        basePrice: Number(basePrice),
        discountPercent: Number(discountPercent || 0),
        categoryId: selectedCatId,
        vegetarian,
        isVegetarian: vegetarian,
        available: true,
        isAvailable: true,
        preparationTimeMinutes: Number(prepTime || 15),
      });
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['owner-foods'] });
      toast.success('Menu item added');
      setName('');
      setDescription('');
      setBasePrice('');
      setDiscountPercent('0');
      setVegetarian(true);
      setPrepTime('15');
      setShowAddForm(false);
    },
    onError: (err: any) => {
      toast.error(err?.response?.data?.message || 'Failed to add menu item');
    },
  });

  const deleteFoodMutation = useMutation({
    mutationFn: async (id: number) => api.delete(`/foods/${id}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['owner-foods'] });
      toast.success('Menu item removed');
    },
    onError: (err: any) => {
      toast.error(err?.response?.data?.message || 'Failed to remove menu item');
    },
  });

  const handleAddSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !basePrice || Number(basePrice) < 0) {
      toast.error('Please enter a valid item name and price');
      return;
    }
    if (!categoryId && categories.length === 0) {
      toast.error('No categories available');
      return;
    }
    createFoodMutation.mutate();
  };

  if (isLoading) return <div className="flex justify-center py-12"><Spinner /></div>;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-bold text-text-primary">Menu Management</h1>
        <Button
          size="sm"
          onClick={() => setShowAddForm((prev) => !prev)}
        >
          {showAddForm ? (
            <>
              <X className="w-4 h-4 mr-1.5" /> Close Form
            </>
          ) : (
            <>
              <Plus className="w-4 h-4 mr-1.5" /> Add New Item
            </>
          )}
        </Button>
      </div>

      {showAddForm && (
        <form
          onSubmit={handleAddSubmit}
          className="bg-surface border border-border rounded-xl p-5 space-y-4 shadow-sm"
        >
          <h2 className="text-lg font-bold text-text-primary">Add New Menu Item</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Item Name *</label>
              <input
                type="text"
                required
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="e.g. Paneer Tikka Masala"
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Category *</label>
              <select
                value={categoryId || (categories[0]?.id ?? '')}
                onChange={(e) => setCategoryId(e.target.value)}
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
              >
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Price (₹) *</label>
              <input
                type="number"
                required
                min="0"
                step="0.01"
                value={basePrice}
                onChange={(e) => setBasePrice(e.target.value)}
                placeholder="299"
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Discount (%)</label>
              <input
                type="number"
                min="0"
                max="100"
                value={discountPercent}
                onChange={(e) => setDiscountPercent(e.target.value)}
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-text-secondary mb-1">Prep Time (mins)</label>
              <input
                type="number"
                min="1"
                value={prepTime}
                onChange={(e) => setPrepTime(e.target.value)}
                className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>

            <div className="flex items-center gap-2 pt-5">
              <input
                id="veg-checkbox"
                type="checkbox"
                checked={vegetarian}
                onChange={(e) => setVegetarian(e.target.checked)}
                className="h-4 w-4 accent-primary"
              />
              <label htmlFor="veg-checkbox" className="text-sm font-medium text-text-primary">
                Vegetarian
              </label>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-text-secondary mb-1">Description</label>
            <textarea
              rows={2}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Rich tomato-cashew gravy with char-grilled paneer cubes..."
              className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
            />
          </div>

          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" size="sm" onClick={() => setShowAddForm(false)}>
              Cancel
            </Button>
            <Button type="submit" size="sm" disabled={createFoodMutation.isPending}>
              {createFoodMutation.isPending ? 'Adding...' : 'Save Item'}
            </Button>
          </div>
        </form>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {foods.map((food) => {
          const isAvail = Boolean(food.available ?? food.isAvailable);
          return (
            <div key={food.id} className="bg-surface border border-border rounded-xl p-4 flex flex-col justify-between gap-3">
              <div>
                <div className="flex justify-between items-start gap-2">
                  <h3 className="font-bold text-text-primary">{food.name}</h3>
                  <Badge variant={isAvail ? 'success' : 'danger'}>{isAvail ? 'In Stock' : 'Out of Stock'}</Badge>
                </div>
                <p className="text-xs text-text-secondary mt-0.5">{food.categoryName} • ₹{food.basePrice}</p>
                {food.description && (
                  <p className="text-xs text-text-secondary/80 mt-1.5 line-clamp-2">{food.description}</p>
                )}
              </div>
              <div className="flex gap-2">
                <Button
                  size="sm"
                  className="flex-1"
                  variant={isAvail ? 'outline' : 'primary'}
                  onClick={() => toggleAvailMutation.mutate({ id: food.id, available: !isAvail })}
                >
                  {isAvail ? 'Mark Unavailable' : 'Mark Available'}
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  className="text-red-600 border-red-200 hover:bg-red-50"
                  title="Remove item"
                  disabled={deleteFoodMutation.isPending}
                  onClick={() => {
                    if (window.confirm(`Remove "${food.name}" from menu?`)) {
                      deleteFoodMutation.mutate(food.id);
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
