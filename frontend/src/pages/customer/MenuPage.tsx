import React, { useState, useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Search, Clock } from 'lucide-react';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Button, Spinner, Badge } from '../../components/ui';
import { useCart } from '../../hooks/useCart';

interface CategoryItem {
  id: number;
  name: string;
}

interface FoodItem {
  id: number;
  name: string;
  description?: string;
  basePrice: number;
  discountPercent?: number;
  preparationTimeMinutes?: number;
  categoryId?: number;
  categoryName?: string;
  vegetarian?: boolean;
  isVegetarian?: boolean;
  available?: boolean;
  isAvailable?: boolean;
}

export const MenuPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialCat = searchParams.get('category') ? Number(searchParams.get('category')) : null;
  const [selectedCategory, setSelectedCategory] = useState<number | null>(initialCat);
  const [searchQuery, setSearchQuery] = useState('');
  const [vegOnly, setVegOnly] = useState(false);
  const { addItem } = useCart();

  const { data: categories = [] } = useQuery<CategoryItem[]>({
    queryKey: ['categories'],
    queryFn: async () => (await api.get('/categories')).data.data || [],
  });

  const { data: foods = [], isLoading } = useQuery<FoodItem[]>({
    queryKey: ['foods'],
    queryFn: async () => (await api.get('/foods')).data.data || [],
  });

  const filteredFoods = useMemo(() => {
    return foods.filter((food) => {
      if (selectedCategory && food.categoryId !== selectedCategory) return false;
      const isVeg = Boolean(food.vegetarian ?? food.isVegetarian);
      if (vegOnly && !isVeg) return false;
      if (searchQuery.trim()) {
        const q = searchQuery.toLowerCase();
        const matchName = food.name.toLowerCase().includes(q);
        const matchDesc = (food.description || '').toLowerCase().includes(q);
        if (!matchName && !matchDesc) return false;
      }
      return true;
    });
  }, [foods, selectedCategory, vegOnly, searchQuery]);

  const handleCategoryClick = (catId: number | null) => {
    setSelectedCategory(catId);
    if (catId) {
      setSearchParams({ category: String(catId) });
    } else {
      setSearchParams({});
    }
  };

  const handleAddToCart = (food: FoodItem) => {
    const isAvail = Boolean(food.available ?? food.isAvailable);
    if (!isAvail) {
      toast.error(`${food.name} is currently unavailable`);
      return;
    }
    const discount = food.discountPercent || 0;
    addItem(
      {
        id: food.id,
        name: food.name,
        description: food.description || '',
        basePrice: Number(food.basePrice),
        discountPercent: discount,
        isVegetarian: Boolean(food.vegetarian ?? food.isVegetarian),
        isAvailable: isAvail,
        preparationTimeMinutes: food.preparationTimeMinutes || 0,
        category: { id: food.categoryId || 0, name: food.categoryName || 'Menu', sortOrder: 0 },
      },
      1
    );
    toast.success(`Added ${food.name} to cart`);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold text-text-primary">Our Menu</h1>
          <p className="text-text-secondary text-sm">Freshly prepared authentic dishes</p>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          <div className="relative">
            <Search className="w-4 h-4 text-text-secondary absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search dishes..."
              className="pl-9 pr-4 py-2 rounded-lg border border-border bg-surface text-sm focus:outline-none focus:ring-2 focus:ring-primary"
            />
          </div>
          <label className="flex items-center gap-2 text-sm font-medium text-text-primary cursor-pointer bg-surface px-3 py-2 rounded-lg border border-border">
            <input
              type="checkbox"
              checked={vegOnly}
              onChange={(e) => setVegOnly(e.target.checked)}
              className="accent-green-600"
            />
            Veg Only
          </label>
        </div>
      </div>

      {/* Category Filter Pills */}
      <div className="flex flex-wrap gap-2">
        <button
          onClick={() => handleCategoryClick(null)}
          className={`px-4 py-1.5 rounded-full text-sm font-medium transition-colors ${
            selectedCategory === null
              ? 'bg-primary text-white'
              : 'bg-surface border border-border text-text-primary hover:border-primary'
          }`}
        >
          All Categories
        </button>
        {categories.map((cat) => (
          <button
            key={cat.id}
            onClick={() => handleCategoryClick(cat.id)}
            className={`px-4 py-1.5 rounded-full text-sm font-medium transition-colors ${
              selectedCategory === cat.id
                ? 'bg-primary text-white'
                : 'bg-surface border border-border text-text-primary hover:border-primary'
            }`}
          >
            {cat.name}
          </button>
        ))}
      </div>

      {isLoading ? (
        <div className="flex justify-center py-16">
          <Spinner />
        </div>
      ) : filteredFoods.length === 0 ? (
        <div className="bg-surface border border-border rounded-xl p-10 text-center text-text-secondary">
          No dishes match your filter.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {filteredFoods.map((food) => {
            const isVeg = Boolean(food.vegetarian ?? food.isVegetarian);
            const isAvail = Boolean(food.available ?? food.isAvailable ?? true);
            const discount = food.discountPercent || 0;
            const effectivePrice = (food.basePrice * (1 - discount / 100)).toFixed(2);
            return (
              <div
                key={food.id}
                className="bg-surface border border-border rounded-xl p-5 flex flex-col justify-between shadow-sm hover:shadow-md transition-shadow"
              >
                <div>
                  <div className="flex items-center justify-between mb-2">
                    <span
                      className={`px-2 py-0.5 text-xs font-semibold rounded ${
                        isVeg ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'
                      }`}
                    >
                      {isVeg ? 'VEG' : 'NON-VEG'}
                    </span>
                    <div className="flex items-center gap-2">
                      {discount > 0 && <Badge variant="success">{discount}% OFF</Badge>}
                      <span className="flex items-center gap-1 text-xs text-text-secondary">
                        <Clock className="w-3.5 h-3.5" />
                        {food.preparationTimeMinutes || 20}m
                      </span>
                    </div>
                  </div>
                  <h3 className="text-lg font-bold text-text-primary">{food.name}</h3>
                  <p className="text-xs text-text-secondary mb-2">{food.categoryName}</p>
                  <p className="text-sm text-text-secondary mb-4">{food.description}</p>
                </div>
                <div className="flex items-center justify-between pt-3 border-t border-border">
                  <div>
                    <span className="text-lg font-bold text-text-primary">₹{effectivePrice}</span>
                    {discount > 0 && (
                      <span className="ml-2 text-xs text-text-secondary line-through">₹{food.basePrice}</span>
                    )}
                  </div>
                  <Button size="sm" disabled={!isAvail} onClick={() => handleAddToCart(food)}>
                    {isAvail ? 'Add to Cart' : 'Unavailable'}
                  </Button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
