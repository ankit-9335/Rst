import React, { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Clock,
  MapPin,
  UtensilsCrossed,
  ArrowRight,
  Phone,
  Search,
  Sparkles,
  Tag,
  Copy,
  Plus,
  Minus,
  ExternalLink,
  ShoppingBag,
} from 'lucide-react';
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
  const { cart, addItem, updateQuantity, removeItem, itemCount, subtotal } = useCart();
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | 'ALL'>('ALL');
  const [vegOnly, setVegOnly] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');

  const { data: restaurant, isLoading: restaurantLoading } = useQuery({
    queryKey: ['restaurant'],
    queryFn: async () => (await api.get('/restaurant')).data.data,
    refetchInterval: 60000,
  });

  const { data: categories = [] } = useQuery<CategoryItem[]>({
    queryKey: ['categories'],
    queryFn: async () => (await api.get('/categories')).data.data || [],
  });

  const { data: foods = [], isLoading: foodsLoading } = useQuery<FoodItem[]>({
    queryKey: ['foods'],
    queryFn: async () => (await api.get('/foods')).data.data || [],
  });

  const { data: coupons = [] } = useQuery<any[]>({
    queryKey: ['public-coupons'],
    queryFn: async () => (await api.get('/coupons')).data.data || [],
  });

  const isStoreOpen = restaurantLoading || !restaurant ? null : Boolean(restaurant.open);
  const openingHoursText =
    restaurant?.openingTime && restaurant?.closingTime
      ? `${String(restaurant.openingTime).slice(0, 5)} – ${String(restaurant.closingTime).slice(0, 5)} IST`
      : 'Hours loading...';

  const filteredFoods = useMemo(() => {
    return foods.filter((food) => {
      const isVeg = Boolean(food.vegetarian ?? food.isVegetarian);
      if (vegOnly && !isVeg) return false;
      if (selectedCategoryId !== 'ALL' && food.categoryId !== selectedCategoryId) return false;
      if (
        searchQuery.trim() &&
        !food.name.toLowerCase().includes(searchQuery.toLowerCase()) &&
        !(food.description || '').toLowerCase().includes(searchQuery.toLowerCase())
      ) {
        return false;
      }
      return true;
    });
  }, [foods, vegOnly, selectedCategoryId, searchQuery]);

  const getCartEntry = (foodId: number) => cart.items.find((i) => i.food.id === foodId);

  const handleQuickAdd = (food: FoodItem) => {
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

  const copyCoupon = async (code: string) => {
    try {
      if (!navigator.clipboard?.writeText) {
        throw new Error('Clipboard unavailable');
      }
      await navigator.clipboard.writeText(code);
      toast.success(`Coupon ${code} copied!`);
    } catch {
      toast(`Use code: ${code} at checkout`, { icon: '🏷️' });
    }
  };

  return (
    <div className="space-y-12">
      {/* Hero Banner */}
      <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-secondary via-[#2A1F1A] to-accent text-white p-7 md:p-12 shadow-2xl border border-primary/30">
        <div className="flex flex-col lg:flex-row items-center gap-8 lg:gap-12">
          <div className="shrink-0 relative">
            <img
              src="/dalchini-logo.jpg"
              alt="DALCHINI — The Taste of India"
              className="w-36 h-36 md:w-44 md:h-44 rounded-full object-cover border-4 border-primary/80 shadow-2xl"
            />
            {isStoreOpen !== null && (
              <span
                className={`absolute -bottom-2 left-1/2 -translate-x-1/2 px-3 py-0.5 rounded-full text-xs font-bold shadow ${
                  isStoreOpen ? 'bg-emerald-500 text-white' : 'bg-red-600 text-white'
                }`}
              >
                {isStoreOpen ? '● OPEN NOW' : '● CLOSED'}
              </span>
            )}
          </div>

          <div className="max-w-2xl space-y-4 text-center lg:text-left">
            <div className="flex flex-wrap items-center justify-center lg:justify-start gap-2.5">
              <Badge variant="warning">Royal Heritage Kitchen</Badge>
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-white/10 text-gray-200 text-xs">
                <Clock className="w-3.5 h-3.5 text-primary-light" /> {openingHoursText}
              </span>
            </div>

            <div>
              <h1 className="font-display text-4xl md:text-6xl font-extrabold tracking-wider text-primary-light">
                DALCHINI
              </h1>
              <p className="font-tagline italic text-2xl md:text-3xl font-semibold text-gray-200 mt-1">
                The Taste of India
              </p>
            </div>

            <p className="text-gray-200/90 text-sm md:text-base leading-relaxed">
              {restaurant?.description ||
                'Experience the richness of traditional Indian spices and royal heritage delicacies, crafted fresh and delivered warm to your doorstep.'}
            </p>

            <div className="flex flex-wrap items-center justify-center lg:justify-start gap-5 text-xs md:text-sm text-gray-300 pt-1">
              <span className="flex items-center gap-1.5">
                <MapPin className="w-4 h-4 text-primary-light shrink-0" />
                {restaurant?.address || 'Ada Colony, Pathak Market, Naini, Prayagraj'}
              </span>
              <a
                href={`tel:${restaurant?.phone || '+919454563856'}`}
                className="flex items-center gap-1.5 hover:text-primary-light transition-colors"
              >
                <Phone className="w-4 h-4 text-primary-light" />
                {restaurant?.phone || '+91 94545 63856'}
              </a>
            </div>

            <div className="pt-2 flex flex-wrap justify-center lg:justify-start gap-3">
              <Link to="/menu">
                <Button size="lg" className="gap-2 bg-primary hover:bg-primary-dark text-secondary font-bold">
                  Explore Full Menu <ArrowRight className="w-4 h-4" />
                </Button>
              </Link>
              <a
                href="https://share.google/hcpvbTQUGM8Cira7C"
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl border border-white/25 bg-white/10 hover:bg-white/20 text-sm font-semibold text-white transition-all"
              >
                <MapPin className="w-4 h-4 text-primary-light" /> View on Google <ExternalLink className="w-3.5 h-3.5" />
              </a>
            </div>
          </div>
        </div>
      </section>

      {/* Store Closed Notice */}
      {isStoreOpen === false && (
        <div className="bg-amber-50 border border-amber-300 text-amber-900 rounded-2xl p-4 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <Clock className="w-5 h-5 text-amber-700 shrink-0" />
            <div>
              <p className="font-bold text-sm">Dalchini is currently closed</p>
              <p className="text-xs text-amber-800">
                Operating hours: {openingHoursText}. Feel free to browse the menu!
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Active Offers / Coupons Strip */}
      {coupons.length > 0 && (
        <section className="space-y-3">
          <div className="flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-text-primary">Today&apos;s Special Offers</h2>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {coupons.slice(0, 3).map((coupon) => (
              <div
                key={coupon.id}
                className="bg-gradient-to-r from-amber-50 to-orange-50/60 border border-primary/30 rounded-xl p-4 flex items-center justify-between gap-3"
              >
                <div>
                  <div className="flex items-center gap-1.5">
                    <Tag className="w-4 h-4 text-primary" />
                    <span className="font-extrabold text-primary tracking-wide">{coupon.code}</span>
                  </div>
                  <p className="text-xs text-text-secondary mt-1">
                    {coupon.discountType === 'PERCENTAGE'
                      ? `${coupon.discountValue}% OFF`
                      : `₹${coupon.discountValue} OFF`}{' '}
                    on orders above ₹{coupon.minOrderAmount}
                  </p>
                </div>
                <button
                  onClick={() => copyCoupon(coupon.code)}
                  className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-surface border border-primary/30 text-xs font-semibold text-primary hover:bg-primary hover:text-secondary transition-colors shrink-0"
                >
                  <Copy className="w-3.5 h-3.5" /> Copy
                </button>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Interactive Menu Explorer */}
      <section className="space-y-5">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <h2 className="text-2xl font-bold text-text-primary">Interactive Menu</h2>
            <p className="text-sm text-text-secondary">Filter by category, search your cravings, and add directly to cart</p>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <div className="relative">
              <Search className="w-4 h-4 text-text-secondary absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search biryani, paneer..."
                className="pl-9 pr-3 py-2 text-sm border border-border rounded-xl bg-surface text-text-primary focus:outline-none focus:ring-2 focus:ring-primary/30 w-56"
              />
            </div>

            <button
              onClick={() => setVegOnly((v) => !v)}
              className={`px-3.5 py-2 rounded-xl text-xs font-semibold border transition-all ${
                vegOnly
                  ? 'bg-emerald-600 text-white border-emerald-600'
                  : 'bg-surface text-text-secondary border-border hover:border-emerald-600'
              }`}
            >
              ● Pure Veg Only
            </button>
          </div>
        </div>

        {/* Category Filter Pills */}
        {categories.length > 0 && (
          <div className="flex flex-wrap gap-2">
            <button
              onClick={() => setSelectedCategoryId('ALL')}
              className={`px-4 py-2 rounded-full text-xs font-semibold transition-all ${
                selectedCategoryId === 'ALL'
                  ? 'bg-secondary text-primary-light shadow-sm'
                  : 'bg-surface border border-border text-text-secondary hover:border-primary'
              }`}
            >
              All Dishes ({foods.length})
            </button>
            {categories.map((cat) => (
              <button
                key={cat.id}
                onClick={() => setSelectedCategoryId(cat.id)}
                className={`inline-flex items-center gap-1.5 px-4 py-2 rounded-full text-xs font-semibold transition-all ${
                  selectedCategoryId === cat.id
                    ? 'bg-secondary text-primary-light shadow-sm'
                    : 'bg-surface border border-border text-text-secondary hover:border-primary'
                }`}
              >
                <UtensilsCrossed className="w-3.5 h-3.5" />
                {cat.name}
              </button>
            ))}
          </div>
        )}

        {/* Dish Grid */}
        {foodsLoading ? (
          <div className="flex justify-center py-12"><Spinner /></div>
        ) : filteredFoods.length === 0 ? (
          <div className="bg-surface border border-border rounded-2xl p-8 text-center text-text-secondary">
            No dishes match your filter. Try clearing the search or category filter.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            {filteredFoods.slice(0, 9).map((food) => {
              const isVeg = Boolean(food.vegetarian ?? food.isVegetarian);
              const discount = food.discountPercent || 0;
              const finalPrice = Number((food.basePrice * (1 - discount / 100)).toFixed(2));
              const cartEntry = getCartEntry(food.id);

              return (
                <div
                  key={food.id}
                  className="bg-surface border border-border rounded-2xl p-5 flex flex-col justify-between gap-4 hover:border-primary/60 hover:shadow-md transition-all"
                >
                  <div>
                    <div className="flex items-start justify-between gap-2">
                      <span
                        className={`inline-flex items-center gap-1 text-xs font-semibold px-2 py-0.5 rounded-full ${
                          isVeg ? 'bg-green-50 text-green-700' : 'bg-red-50 text-red-700'
                        }`}
                      >
                        <span className={`w-2 h-2 rounded-full ${isVeg ? 'bg-green-600' : 'bg-red-600'}`} />
                        {isVeg ? 'Veg' : 'Non-Veg'}
                      </span>
                      {discount > 0 && <Badge variant="warning">{discount}% OFF</Badge>}
                    </div>

                    <h3 className="font-bold text-lg text-text-primary mt-2">{food.name}</h3>
                    <p className="text-xs text-primary font-medium">{food.categoryName}</p>
                    <p className="text-sm text-text-secondary mt-1.5 line-clamp-2">{food.description}</p>
                  </div>

                  <div className="flex items-center justify-between pt-3 border-t border-border/70">
                    <div>
                      <span className="text-lg font-bold text-text-primary">₹{finalPrice}</span>
                      {discount > 0 && (
                        <span className="text-xs text-text-secondary line-through ml-1.5">₹{food.basePrice}</span>
                      )}
                    </div>

                    {!cartEntry ? (
                      <Button size="sm" onClick={() => handleQuickAdd(food)}>
                        <Plus className="w-3.5 h-3.5 mr-1" /> Add
                      </Button>
                    ) : (
                      <div className="flex items-center gap-2 bg-primary/15 border border-primary/30 rounded-lg px-2 py-1">
                        <button
                          onClick={() =>
                            cartEntry.quantity <= 1
                              ? removeItem(cartEntry.id)
                              : updateQuantity(cartEntry.id, cartEntry.quantity - 1)
                          }
                          className="p-0.5 text-primary hover:bg-primary/20 rounded"
                        >
                          <Minus className="w-3.5 h-3.5" />
                        </button>
                        <span className="text-sm font-bold text-secondary w-5 text-center">{cartEntry.quantity}</span>
                        <button
                          onClick={() => updateQuantity(cartEntry.id, cartEntry.quantity + 1)}
                          className="p-0.5 text-primary hover:bg-primary/20 rounded"
                        >
                          <Plus className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}

        <div className="flex justify-center pt-2">
          <Link to="/menu">
            <Button variant="outline" size="lg" className="gap-2">
              View All {foods.length} Dishes <ArrowRight className="w-4 h-4" />
            </Button>
          </Link>
        </div>
      </section>

      {/* Visit Dalchini / Google Location Card */}
      <section className="bg-surface border border-border rounded-3xl p-6 md:p-8 grid grid-cols-1 md:grid-cols-2 gap-6 items-center">
        <div className="space-y-3">
          <Badge variant="warning">Visit Our Restaurant</Badge>
          <h2 className="text-2xl font-bold text-text-primary">Dine With Us in Naini, Prayagraj</h2>
          <p className="text-sm text-text-secondary leading-relaxed">
            Whether you&apos;re craving royal tandoori kebabs, slow-cooked Dal Makhani, or fragrant Awadhi Biryani,
            visit our dining room or order online for hot doorstep delivery.
          </p>
          <div className="space-y-2 text-sm text-text-primary pt-1">
            <p className="flex items-center gap-2">
              <MapPin className="w-4 h-4 text-primary shrink-0" />
              Ada Colony, Pathak Market, Naini, Prayagraj, Uttar Pradesh
            </p>
            <p className="flex items-center gap-2">
              <Phone className="w-4 h-4 text-primary shrink-0" />
              <a href="tel:+919454563856" className="hover:text-primary font-medium">+91 94545 63856</a>
            </p>
            <p className="flex items-center gap-2">
              <Clock className="w-4 h-4 text-primary shrink-0" />
              Open Daily: 9:00 AM – 11:00 PM IST
            </p>
          </div>
          <div className="pt-2">
            <a
              href="https://share.google/hcpvbTQUGM8Cira7C"
              target="_blank"
              rel="noopener noreferrer"
            >
              <Button size="sm" variant="outline" className="gap-1.5">
                Open Google Listing & Reviews <ExternalLink className="w-3.5 h-3.5" />
              </Button>
            </a>
          </div>
        </div>

        <div className="rounded-2xl overflow-hidden border border-border h-60 bg-muted">
          <iframe
            title="Dalchini The Taste of India Location"
            src="https://maps.google.com/maps?q=Dalchini+The+Taste+of+India+Ada+Colony+Pathak+Market+Naini+Prayagraj&output=embed"
            className="w-full h-full border-0"
            loading="lazy"
            referrerPolicy="no-referrer-when-downgrade"
          />
        </div>
      </section>

      {/* Floating Cart Bar when items are in cart */}
      {itemCount > 0 && (
        <div className="fixed bottom-4 left-1/2 -translate-x-1/2 z-40 w-[92%] max-w-md bg-secondary text-white rounded-2xl shadow-2xl border border-primary/40 px-5 py-3 flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <ShoppingBag className="w-5 h-5 text-primary-light" />
            <div>
              <p className="text-sm font-bold">{itemCount} item{itemCount > 1 ? 's' : ''} in cart</p>
              <p className="text-xs text-primary-light font-semibold">Subtotal: ₹{subtotal.toFixed(2)}</p>
            </div>
          </div>
          <Link to="/cart">
            <Button size="sm" className="bg-primary text-secondary font-bold hover:bg-primary-dark">
              View Cart <ArrowRight className="w-3.5 h-3.5 ml-1" />
            </Button>
          </Link>
        </div>
      )}
    </div>
  );
};
