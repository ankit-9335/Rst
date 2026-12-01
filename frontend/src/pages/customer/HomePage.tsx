import React from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Clock, MapPin, UtensilsCrossed, ArrowRight } from 'lucide-react';
import toast from 'react-hot-toast';
import api from '../../lib/axios';
import { Button, Spinner, Badge } from '../../components/ui';
import { useCart } from '../../hooks/useCart';

interface CategoryItem {
  id: number;
  name: string;
  description?: string;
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

export const HomePage: React.FC = () => {
  const { addItem } = useCart();

  const { data: restaurant } = useQuery({
    queryKey: ['restaurant'],
    queryFn: async () => (await api.get('/restaurant')).data.data,
  });

  const { data: categories = [] } = useQuery<CategoryItem[]>({
    queryKey: ['categories'],
    queryFn: async () => (await api.get('/categories')).data.data || [],
  });

  const { data: foods = [], isLoading: foodsLoading } = useQuery<FoodItem[]>({
    queryKey: ['foods'],
    queryFn: async () => (await api.get('/foods')).data.data || [],
  });

  const handleQuickAdd = (food: FoodItem) => {
    const discount = food.discountPercent || 0;
    const finalPrice = Number((food.basePrice * (1 - discount / 100)).toFixed(2));
    addItem(
      {
        id: food.id,
        name: food.name,
        description: food.description || '',
        basePrice: finalPrice,
        discountPercent: discount,
        isVegetarian: Boolean(food.vegetarian ?? food.isVegetarian),
        isAvailable: Boolean(food.available ?? food.isAvailable ?? true),
        preparationTimeMinutes: food.preparationTimeMinutes || 20,
        category: { id: food.categoryId || 0, name: food.categoryName || 'Menu', sortOrder: 0 },
      },
      1
    );
    toast.success(`Added ${food.name} to cart`);
  };

  return (
    <div className="space-y-12">
      {/* Hero Banner */}
      <section className="rounded-2xl bg-gradient-to-br from-secondary via-[#2A1F1A] to-accent text-white p-8 md:p-14 shadow-xl border border-primary/25">
        <div className="flex flex-col md:flex-row items-center gap-8 md:gap-12">
          <div className="shrink-0">
            <img
              src="/dalchini-logo.jpg"
              alt="DALCHINI — The Taste of India"
              className="w-36 h-36 md:w-44 md:h-44 rounded-full object-cover border-4 border-primary/70 shadow-2xl"
            />
          </div>
          <div className="max-w-2xl space-y-4 text-center md:text-left">
            <Badge variant="warning">Royal Heritage Kitchen</Badge>
            <div>
              <h1 className="font-display text-4xl md:text-6xl font-extrabold tracking-wider text-primary-light">
                DALCHINI
              </h1>
              <p className="font-tagline italic text-2xl md:text-3xl font-semibold text-gray-200 mt-1">
                The Taste of India
              </p>
            </div>
            <p className="text-gray-200/90 text-base md:text-lg leading-relaxed">
              {restaurant?.description ||
                'Experience the richness of traditional Indian spices and royal heritage delicacies, crafted fresh and delivered warm to your doorstep.'}
            </p>
            <div className="flex flex-wrap items-center justify-center md:justify-start gap-6 text-sm text-gray-300 pt-1">
              {restaurant?.city && (
                <span className="flex items-center gap-1.5">
                  <MapPin className="w-4 h-4 text-primary-light" />
                  {restaurant.addressLine}, {restaurant.city}
                </span>
              )}
              <span className="flex items-center gap-1.5">
                <Clock className="w-4 h-4 text-primary-light" />
                Avg prep: {restaurant?.averagePreparationTimeMinutes || 30} mins
              </span>
            </div>
            <div className="pt-2 flex flex-wrap justify-center md:justify-start gap-4">
              <Link to="/menu">
                <Button size="lg" className="gap-2 bg-primary hover:bg-primary-dark text-secondary font-bold">
                  Explore Full Menu <ArrowRight className="w-4 h-4" />
                </Button>
              </Link>
            </div>
          </div>
        </div>
      </section>

      {/* Categories */}
      {categories.length > 0 && (
        <section>
          <div className="flex items-center justify-between mb-5">
            <h2 className="text-2xl font-bold text-text-primary">Browse by Category</h2>
            <Link to="/menu" className="text-sm font-medium text-primary hover:underline">
              View All
            </Link>
          </div>
          <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-4">
            {categories.map((cat) => (
              <Link
                key={cat.id}
                to={`/menu?category=${cat.id}`}
                className="bg-surface border border-border rounded-xl p-4 text-center hover:border-primary hover:shadow-md transition-all"
              >
                <UtensilsCrossed className="w-6 h-6 text-primary mx-auto mb-2" />
                <p className="font-semibold text-sm text-text-primary line-clamp-2">{cat.name}</p>
              </Link>
            ))}
          </div>
        </section>
      )}

      {/* Featured Dishes */}
      <section>
        <div className="flex items-center justify-between mb-5">
          <h2 className="text-2xl font-bold text-text-primary">Popular Dishes</h2>
          <Link to="/menu" className="text-sm font-medium text-primary hover:underline">
            See All Dishes
          </Link>
        </div>

        {foodsLoading ? (
          <div className="flex justify-center py-12">
            <Spinner />
          </div>
        ) : foods.length === 0 ? (
          <div className="bg-surface border border-border rounded-xl p-8 text-center text-text-secondary">
            No dishes available right now.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {foods.slice(0, 6).map((food) => {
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
                    <div className="flex items-start justify-between gap-2 mb-2">
                      <span
                        className={`inline-block px-2 py-0.5 text-xs font-semibold rounded ${
                          isVeg ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'
                        }`}
                      >
                        {isVeg ? 'VEG' : 'NON-VEG'}
                      </span>
                      {discount > 0 && <Badge variant="success">{discount}% OFF</Badge>}
                    </div>
                    <h3 className="text-lg font-bold text-text-primary">{food.name}</h3>
                    <p className="text-xs text-text-secondary mb-2">{food.categoryName}</p>
                    <p className="text-sm text-text-secondary line-clamp-2 mb-4">{food.description}</p>
                  </div>
                  <div className="flex items-center justify-between pt-3 border-t border-border">
                    <div>
                      <span className="text-lg font-bold text-text-primary">₹{effectivePrice}</span>
                      {discount > 0 && (
                        <span className="ml-2 text-xs text-text-secondary line-through">₹{food.basePrice}</span>
                      )}
                    </div>
                    <Button size="sm" disabled={!isAvail} onClick={() => handleQuickAdd(food)}>
                      {isAvail ? 'Add to Cart' : 'Unavailable'}
                    </Button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
};
