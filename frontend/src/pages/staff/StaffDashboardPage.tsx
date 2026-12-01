import React, { useMemo, useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import { Plus, Minus, Search, Utensils, CheckCircle2, ChefHat, Receipt } from 'lucide-react';
import api from '../../lib/axios';
import { Badge, Button, Spinner } from '../../components/ui';

interface StaffFood {
  id: number;
  name: string;
  basePrice: number;
  discountPercent?: number;
  categoryId?: number;
  categoryName?: string;
  vegetarian?: boolean;
  isVegetarian?: boolean;
  available?: boolean;
  isAvailable?: boolean;
}

const TABLES = [
  'Table 1', 'Table 2', 'Table 3', 'Table 4',
  'Table 5', 'Table 6', 'Table 7', 'Table 8',
  'Table 9', 'Table 10', 'Table 11', 'Table 12',
  'Counter / Takeaway',
];

function parseTableInfo(snapshot?: string): { tableNumber?: string; guestName?: string; guestPhone?: string } {
  if (!snapshot) return {};
  try {
    return JSON.parse(snapshot);
  } catch {
    return {};
  }
}

export const StaffDashboardPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [activeTab, setActiveTab] = useState<'pos' | 'orders'>('pos');
  const [tableNumber, setTableNumber] = useState('Table 1');
  const [customerName, setCustomerName] = useState('');
  const [customerPhone, setCustomerPhone] = useState('');
  const [specialInstructions, setSpecialInstructions] = useState('');
  const [search, setSearch] = useState('');
  const [selectedCategory, setSelectedCategory] = useState<string>('ALL');
  const [cart, setCart] = useState<Record<number, number>>({});
  const [orderFilter, setOrderFilter] = useState<'ACTIVE' | 'DINE_IN' | 'ALL'>('ACTIVE');

  const { data: foods = [], isLoading: foodsLoading } = useQuery<StaffFood[]>({
    queryKey: ['staff-foods'],
    queryFn: async () => (await api.get('/foods')).data.data || [],
  });

  const { data: orders = [], isLoading: ordersLoading } = useQuery<any[]>({
    queryKey: ['staff-orders'],
    queryFn: async () => (await api.get('/staff/orders')).data.data || [],
    refetchInterval: 10000,
  });

  const categories = useMemo(() => {
    const names = Array.from(new Set(foods.map((f) => f.categoryName).filter(Boolean))) as string[];
    return ['ALL', ...names];
  }, [foods]);

  const filteredFoods = useMemo(() => {
    return foods.filter((f) => {
      const isAvail = Boolean(f.available ?? f.isAvailable ?? true);
      if (!isAvail) return false;
      if (selectedCategory !== 'ALL' && f.categoryName !== selectedCategory) return false;
      if (search.trim() && !f.name.toLowerCase().includes(search.toLowerCase())) return false;
      return true;
    });
  }, [foods, selectedCategory, search]);

  const cartItems = useMemo(() => {
    return Object.entries(cart)
      .filter(([, qty]) => qty > 0)
      .map(([idStr, qty]) => {
        const food = foods.find((f) => f.id === Number(idStr));
        if (!food) return null;
        const discount = food.discountPercent || 0;
        const unitPrice = Number((food.basePrice * (1 - discount / 100)).toFixed(2));
        return { food, qty, unitPrice, lineTotal: Number((unitPrice * qty).toFixed(2)) };
      })
      .filter(Boolean) as { food: StaffFood; qty: number; unitPrice: number; lineTotal: number }[];
  }, [cart, foods]);

  const cartTotal = useMemo(
    () => cartItems.reduce((sum, item) => sum + item.lineTotal, 0),
    [cartItems]
  );

  const updateQty = (foodId: number, delta: number) => {
    setCart((prev) => {
      const next = (prev[foodId] || 0) + delta;
      if (next <= 0) {
        const copy = { ...prev };
        delete copy[foodId];
        return copy;
      }
      return { ...prev, [foodId]: next };
    });
  };

  const placeOrderMutation = useMutation({
    mutationFn: async () =>
      api.post('/staff/orders', {
        tableNumber,
        customerName: customerName.trim(),
        customerPhone: customerPhone.trim(),
        specialInstructions: specialInstructions.trim(),
        items: cartItems.map((i) => ({ foodId: i.food.id, quantity: i.qty })),
      }),
    onSuccess: (res) => {
      toast.success(res.data?.message || `Order placed for ${tableNumber}`);
      setCart({});
      setCustomerName('');
      setCustomerPhone('');
      setSpecialInstructions('');
      queryClient.invalidateQueries({ queryKey: ['staff-orders'] });
      setActiveTab('orders');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Failed to place order'),
  });

  const updateStatusMutation = useMutation({
    mutationFn: async ({ id, status }: { id: number; status: string }) =>
      api.patch(`/staff/orders/${id}/status`, { status }),
    onSuccess: () => {
      toast.success('Order status updated');
      queryClient.invalidateQueries({ queryKey: ['staff-orders'] });
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Failed to update status'),
  });

  const recordPaymentMutation = useMutation({
    mutationFn: async ({ id, method }: { id: number; method: 'CASH' | 'UPI' | 'CARD' }) =>
      api.post(`/staff/orders/${id}/record-payment?method=${method}`),
    onSuccess: (res) => {
      toast.success(res.data?.message || 'Payment recorded');
      queryClient.invalidateQueries({ queryKey: ['staff-orders'] });
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Failed to record payment'),
  });

  const visibleOrders = useMemo(() => {
    return orders.filter((o) => {
      if (orderFilter === 'DINE_IN' && o.orderType !== 'DINE_IN') return false;
      if (orderFilter === 'ACTIVE' && (o.status === 'DELIVERED' || o.status === 'CANCELLED')) return false;
      return true;
    });
  }, [orders, orderFilter]);

  const activeDineInCount = orders.filter(
    (o) => o.orderType === 'DINE_IN' && o.status !== 'DELIVERED' && o.status !== 'CANCELLED'
  ).length;

  return (
    <div className="space-y-6">
      {/* Header & Tabs */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-text-primary">Restaurant Staff POS</h1>
          <p className="text-sm text-text-secondary">Take dine-in table orders and manage kitchen service</p>
        </div>
        <div className="flex gap-2">
          <Button
            variant={activeTab === 'pos' ? 'primary' : 'outline'}
            size="sm"
            onClick={() => setActiveTab('pos')}
          >
            <Utensils className="w-4 h-4 mr-1.5" /> Take Table Order
          </Button>
          <Button
            variant={activeTab === 'orders' ? 'primary' : 'outline'}
            size="sm"
            onClick={() => setActiveTab('orders')}
          >
            <Receipt className="w-4 h-4 mr-1.5" /> Table Orders ({activeDineInCount} Active)
          </Button>
        </div>
      </div>

      {activeTab === 'pos' ? (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Left: Menu Selection */}
          <div className="lg:col-span-2 space-y-4">
            <div className="flex flex-col sm:flex-row gap-3">
              <div className="relative flex-1">
                <Search className="w-4 h-4 text-text-secondary absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search dishes..."
                  className="w-full pl-9 pr-3 py-2 text-sm border border-border rounded-lg bg-surface text-text-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
              </div>
            </div>

            <div className="flex flex-wrap gap-2">
              {categories.map((cat) => (
                <button
                  key={cat}
                  onClick={() => setSelectedCategory(cat)}
                  className={`px-3 py-1.5 rounded-full text-xs font-medium transition-colors ${
                    selectedCategory === cat
                      ? 'bg-primary text-secondary font-semibold'
                      : 'bg-surface border border-border text-text-secondary hover:border-primary'
                  }`}
                >
                  {cat === 'ALL' ? 'All Categories' : cat}
                </button>
              ))}
            </div>

            {foodsLoading ? (
              <div className="flex justify-center py-10"><Spinner /></div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {filteredFoods.map((food) => {
                  const qty = cart[food.id] || 0;
                  const isVeg = Boolean(food.vegetarian ?? food.isVegetarian);
                  const discount = food.discountPercent || 0;
                  const finalPrice = Number((food.basePrice * (1 - discount / 100)).toFixed(2));
                  return (
                    <div
                      key={food.id}
                      className={`bg-surface border rounded-xl p-3.5 flex items-center justify-between gap-3 ${
                        qty > 0 ? 'border-primary ring-1 ring-primary/20' : 'border-border'
                      }`}
                    >
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5">
                          <span
                            className={`w-2.5 h-2.5 rounded-full shrink-0 ${
                              isVeg ? 'bg-green-600' : 'bg-red-600'
                            }`}
                          />
                          <h3 className="font-semibold text-sm text-text-primary truncate">{food.name}</h3>
                        </div>
                        <p className="text-xs text-text-secondary mt-0.5">{food.categoryName}</p>
                        <p className="text-sm font-bold text-primary mt-1">₹{finalPrice}</p>
                      </div>

                      {qty === 0 ? (
                        <Button size="sm" variant="outline" onClick={() => updateQty(food.id, 1)}>
                          <Plus className="w-3.5 h-3.5 mr-1" /> Add
                        </Button>
                      ) : (
                        <div className="flex items-center gap-2 bg-primary/10 rounded-lg px-2 py-1">
                          <button
                            onClick={() => updateQty(food.id, -1)}
                            className="p-1 text-primary hover:bg-primary/20 rounded"
                          >
                            <Minus className="w-3.5 h-3.5" />
                          </button>
                          <span className="text-sm font-bold w-5 text-center">{qty}</span>
                          <button
                            onClick={() => updateQty(food.id, 1)}
                            className="p-1 text-primary hover:bg-primary/20 rounded"
                          >
                            <Plus className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          {/* Right: Table & Order Summary */}
          <div className="bg-surface border border-border rounded-xl p-5 space-y-4 h-fit sticky top-4">
            <h2 className="text-lg font-bold text-text-primary">Current Table Ticket</h2>

            <div className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-text-secondary mb-1">Select Table *</label>
                <select
                  value={tableNumber}
                  onChange={(e) => setTableNumber(e.target.value)}
                  className="w-full px-3 py-2 text-sm border border-border rounded-lg bg-background text-text-primary"
                >
                  {TABLES.map((t) => (
                    <option key={t} value={t}>{t}</option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <input
                  type="text"
                  value={customerName}
                  onChange={(e) => setCustomerName(e.target.value)}
                  placeholder="Guest name (opt)"
                  className="px-3 py-2 text-xs border border-border rounded-lg bg-background text-text-primary"
                />
                <input
                  type="text"
                  value={customerPhone}
                  onChange={(e) => setCustomerPhone(e.target.value)}
                  placeholder="Phone (opt)"
                  className="px-3 py-2 text-xs border border-border rounded-lg bg-background text-text-primary"
                />
              </div>

              <textarea
                rows={2}
                value={specialInstructions}
                onChange={(e) => setSpecialInstructions(e.target.value)}
                placeholder="Kitchen notes (e.g. less spicy, no onion)..."
                className="w-full px-3 py-2 text-xs border border-border rounded-lg bg-background text-text-primary"
              />
            </div>

            <div className="border-t border-border pt-3 space-y-2 max-h-60 overflow-y-auto">
              {cartItems.length === 0 ? (
                <p className="text-xs text-text-secondary text-center py-4">No dishes selected yet.</p>
              ) : (
                cartItems.map(({ food, qty, lineTotal }) => (
                  <div key={food.id} className="flex justify-between items-center text-sm">
                    <span className="text-text-primary">
                      {qty}x {food.name}
                    </span>
                    <span className="font-semibold">₹{lineTotal.toFixed(2)}</span>
                  </div>
                ))
              )}
            </div>

            <div className="border-t border-border pt-3 flex justify-between items-center font-bold text-base">
              <span>Total Bill (Incl. GST)</span>
              <span className="text-primary">₹{cartTotal.toFixed(2)}</span>
            </div>

            <Button
              fullWidth
              disabled={cartItems.length === 0 || placeOrderMutation.isPending}
              onClick={() => placeOrderMutation.mutate()}
            >
              {placeOrderMutation.isPending ? 'Sending...' : `Send Order (${tableNumber})`}
            </Button>
          </div>
        </div>
      ) : (
        /* Active Restaurant Orders Board */
        <div className="space-y-4">
          <div className="flex gap-2">
            {(['ACTIVE', 'DINE_IN', 'ALL'] as const).map((f) => (
              <button
                key={f}
                onClick={() => setOrderFilter(f)}
                className={`px-3 py-1.5 rounded-full text-xs font-medium ${
                  orderFilter === f
                    ? 'bg-primary text-secondary font-semibold'
                    : 'bg-surface border border-border text-text-secondary'
                }`}
              >
                {f === 'ACTIVE' ? 'Active Orders' : f === 'DINE_IN' ? 'Dine-In Only' : 'All Orders'}
              </button>
            ))}
          </div>

          {ordersLoading ? (
            <div className="flex justify-center py-10"><Spinner /></div>
          ) : visibleOrders.length === 0 ? (
            <div className="bg-surface border border-border rounded-xl p-8 text-center text-text-secondary text-sm">
              No orders matching this filter.
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {visibleOrders.map((order) => {
                const tableMeta = parseTableInfo(order.deliveryAddressSnapshot);
                return (
                  <div key={order.id} className="bg-surface border border-border rounded-xl p-4 space-y-3">
                    <div className="flex justify-between items-start gap-2">
                      <div>
                        <p className="font-bold text-text-primary">
                          {tableMeta.tableNumber || order.orderType} • {order.orderNumber}
                        </p>
                        {tableMeta.guestName && (
                          <p className="text-xs text-text-secondary">
                            Guest: {tableMeta.guestName} {tableMeta.guestPhone ? `(${tableMeta.guestPhone})` : ''}
                          </p>
                        )}
                      </div>
                      <Badge variant={order.status === 'DELIVERED' ? 'success' : 'warning'}>
                        {order.status === 'DELIVERED' ? 'SERVED' : order.status}
                      </Badge>
                    </div>

                    <div className="text-xs text-text-secondary space-y-1 border-y border-border py-2">
                      {(order.items || []).map((it: any, idx: number) => (
                        <div key={idx} className="flex justify-between">
                          <span>{it.quantity}x {it.foodName}</span>
                          <span>₹{Number(it.itemTotal || 0).toFixed(0)}</span>
                        </div>
                      ))}
                      {order.specialInstructions && (
                        <p className="text-amber-700 italic pt-1">Note: {order.specialInstructions}</p>
                      )}
                    </div>

                    <div className="flex justify-between items-center font-bold text-sm">
                      <span>Total</span>
                      <span className="text-primary">₹{Number(order.totalAmount || 0).toFixed(2)}</span>
                    </div>

                    <div className="flex flex-wrap gap-2">
                      {order.status === 'CONFIRMED' && (
                        <Button
                          size="sm"
                          fullWidth
                          onClick={() => updateStatusMutation.mutate({ id: order.id, status: 'PREPARING' })}
                        >
                          <ChefHat className="w-3.5 h-3.5 mr-1" /> Start Preparing
                        </Button>
                      )}
                      {order.status === 'PREPARING' && (
                        <Button
                          size="sm"
                          fullWidth
                          onClick={() => updateStatusMutation.mutate({ id: order.id, status: 'READY_FOR_PICKUP' })}
                        >
                          Mark Ready to Serve
                        </Button>
                      )}
                      {order.status === 'READY_FOR_PICKUP' && (
                        <Button
                          size="sm"
                          fullWidth
                          onClick={() => updateStatusMutation.mutate({ id: order.id, status: 'DELIVERED' })}
                        >
                          <CheckCircle2 className="w-3.5 h-3.5 mr-1" /> Mark Served
                        </Button>
                      )}
                      {order.status === 'DELIVERED' && (
                        <div className="w-full flex gap-1.5 pt-1">
                          {(['CASH', 'UPI', 'CARD'] as const).map((method) => (
                            <Button
                              key={method}
                              size="sm"
                              variant="outline"
                              className="flex-1 text-xs"
                              disabled={recordPaymentMutation.isPending}
                              onClick={() => recordPaymentMutation.mutate({ id: order.id, method })}
                            >
                              Paid {method}
                            </Button>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}
    </div>
  );
};
