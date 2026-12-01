import React from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import { MapPin, Navigation, Phone, User } from 'lucide-react';
import api from '../../lib/axios';
import { Badge, Button, Spinner } from '../../components/ui';

export const DeliveryDashboardPage: React.FC = () => {
  const queryClient = useQueryClient();

  const { data: profile } = useQuery({
    queryKey: ['delivery-profile'],
    queryFn: async () => (await api.get('/delivery/profile')).data.data,
  });

  const { data: stats } = useQuery({
    queryKey: ['delivery-stats'],
    queryFn: async () => (await api.get('/delivery/stats')).data.data,
    refetchInterval: 15000,
  });

  const { data: activeDelivery } = useQuery({
    queryKey: ['delivery-active'],
    queryFn: async () => (await api.get('/delivery/active')).data.data,
    refetchInterval: 10000,
  });

  const { data: availableOrders = [], isLoading } = useQuery<any[]>({
    queryKey: ['delivery-available'],
    queryFn: async () => (await api.get('/delivery/available-orders')).data.data || [],
    refetchInterval: 10000,
  });

  const refreshAll = () => {
    queryClient.invalidateQueries({ queryKey: ['delivery-profile'] });
    queryClient.invalidateQueries({ queryKey: ['delivery-stats'] });
    queryClient.invalidateQueries({ queryKey: ['delivery-active'] });
    queryClient.invalidateQueries({ queryKey: ['delivery-available'] });
  };

  const toggleAvailMutation = useMutation({
    mutationFn: async (available: boolean) => api.patch(`/delivery/availability?available=${available}`),
    onSuccess: () => {
      refreshAll();
      toast.success('Availability updated');
    },
  });

  const claimMutation = useMutation({
    mutationFn: async (orderId: number) => api.post(`/delivery/orders/${orderId}/claim`),
    onSuccess: () => {
      refreshAll();
      toast.success('Order claimed!');
    },
    onError: (err: any) => toast.error(err?.response?.data?.message || 'Could not claim order'),
  });

  const pickupMutation = useMutation({
    mutationFn: async (orderId: number) => api.patch(`/delivery/orders/${orderId}/pickup`),
    onSuccess: () => {
      refreshAll();
      toast.success('Order picked up!');
    },
  });

  const deliverMutation = useMutation({
    mutationFn: async (orderId: number) => api.patch(`/delivery/orders/${orderId}/deliver`),
    onSuccess: () => {
      refreshAll();
      toast.success('Order marked delivered!');
    },
  });

  const isAvail = Boolean(profile?.available ?? profile?.isAvailable);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-2xl font-bold text-text-primary">Delivery Dashboard</h1>
        <Button
          variant={isAvail ? 'primary' : 'outline'}
          onClick={() => toggleAvailMutation.mutate(!isAvail)}
        >
          {isAvail ? 'Online (Available)' : 'Offline (Unavailable)'}
        </Button>
      </div>

      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <div className="bg-surface border border-border rounded-xl p-4">
          <p className="text-xs text-text-secondary">Today Completed</p>
          <p className="text-xl font-bold">{stats?.todayCompleted || 0}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-4">
          <p className="text-xs text-text-secondary">Total Completed</p>
          <p className="text-xl font-bold">{stats?.totalCompleted || 0}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-4">
          <p className="text-xs text-text-secondary">Today Earnings</p>
          <p className="text-xl font-bold text-primary">₹{Number(stats?.todayEarnings || 0).toFixed(2)}</p>
        </div>
        <div className="bg-surface border border-border rounded-xl p-4">
          <p className="text-xs text-text-secondary">Total Earnings</p>
          <p className="text-xl font-bold text-green-600">₹{Number(stats?.totalEarnings || 0).toFixed(2)}</p>
        </div>
      </div>

      {activeDelivery && (() => {
        const activeStatus = activeDelivery.assignmentStatus ?? activeDelivery.status;
        const deliveryAddr = activeDelivery.deliveryAddressSnapshot || '';
        const mapsLink = deliveryAddr
          ? `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(deliveryAddr)}`
          : '';
        const mapsEmbed = deliveryAddr
          ? `https://maps.google.com/maps?q=${encodeURIComponent(deliveryAddr)}&output=embed`
          : '';

        return (
          <div className="bg-surface border-2 border-primary rounded-xl p-5 space-y-4">
            <div className="flex flex-wrap justify-between items-center gap-2">
              <h2 className="font-bold text-lg text-primary">Active Delivery: {activeDelivery.orderNumber}</h2>
              <Badge>{activeStatus}</Badge>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="space-y-2 text-sm">
                {(activeDelivery.customerName || activeDelivery.customerPhone) && (
                  <div className="flex flex-wrap items-center gap-4 text-text-primary">
                    {activeDelivery.customerName && (
                      <span className="inline-flex items-center gap-1.5 font-medium">
                        <User className="w-4 h-4 text-primary" /> {activeDelivery.customerName}
                      </span>
                    )}
                    {activeDelivery.customerPhone && (
                      <a
                        href={`tel:${activeDelivery.customerPhone}`}
                        className="inline-flex items-center gap-1.5 text-primary hover:underline font-medium"
                      >
                        <Phone className="w-4 h-4" /> {activeDelivery.customerPhone}
                      </a>
                    )}
                  </div>
                )}

                {activeDelivery.restaurantAddress && (
                  <p className="text-xs text-text-secondary">
                    <span className="font-semibold text-text-primary">Pickup:</span> {activeDelivery.restaurantName ? `${activeDelivery.restaurantName} — ` : ''}{activeDelivery.restaurantAddress}
                  </p>
                )}

                <div className="flex items-start gap-2 text-text-secondary">
                  <MapPin className="w-4 h-4 text-primary shrink-0 mt-0.5" />
                  <span>
                    <span className="font-semibold text-text-primary">Drop-off:</span>{' '}
                    {deliveryAddr || 'Address not provided'}
                  </span>
                </div>

                {mapsLink && (
                  <a
                    href={mapsLink}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1.5 text-xs font-semibold text-primary hover:underline pt-1"
                  >
                    <Navigation className="w-3.5 h-3.5" /> Open Directions in Google Maps
                  </a>
                )}
              </div>

              {mapsEmbed && (
                <div className="rounded-lg overflow-hidden border border-border h-44 bg-muted">
                  <iframe
                    title="Customer Delivery Location Map"
                    src={mapsEmbed}
                    className="w-full h-full border-0"
                    loading="lazy"
                    referrerPolicy="no-referrer-when-downgrade"
                  />
                </div>
              )}
            </div>

            <div className="flex gap-3 pt-1">
              {(activeStatus === 'ACCEPTED' || activeStatus === 'ASSIGNED') && (
                <Button onClick={() => pickupMutation.mutate(activeDelivery.orderId)}>Mark Picked Up</Button>
              )}
              {activeStatus === 'PICKED_UP' && (
                <Button onClick={() => deliverMutation.mutate(activeDelivery.orderId)}>Mark Delivered</Button>
              )}
            </div>
          </div>
        );
      })()}

      <div className="space-y-3">
        <h2 className="text-xl font-bold text-text-primary">Available Orders Queue</h2>
        {isLoading ? (
          <Spinner />
        ) : availableOrders.length === 0 ? (
          <div className="bg-surface border border-border rounded-xl p-6 text-center text-text-secondary text-sm">
            No orders ready for pickup right now.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {availableOrders.map((order) => {
              const addr = order.deliveryAddressSnapshot || '';
              const mapsUrl = addr
                ? `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(addr)}`
                : '';
              return (
                <div key={order.orderId} className="bg-surface border border-border rounded-xl p-4 space-y-2.5">
                  <div className="flex justify-between font-bold">
                    <span>{order.orderNumber}</span>
                    <span>Fee: ₹{Number(order.deliveryFee || 0).toFixed(2)}</span>
                  </div>
                  {order.customerName && (
                    <p className="text-xs font-medium text-text-primary">{order.customerName}</p>
                  )}
                  <div className="flex items-start gap-1.5 text-xs text-text-secondary">
                    <MapPin className="w-3.5 h-3.5 text-primary shrink-0 mt-0.5" />
                    <span>{addr || 'No address provided'}</span>
                  </div>
                  {mapsUrl && (
                    <a
                      href={mapsUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1 text-xs font-medium text-primary hover:underline"
                    >
                      <Navigation className="w-3 h-3" /> View on Map
                    </a>
                  )}
                  <Button size="sm" fullWidth onClick={() => claimMutation.mutate(order.orderId)}>
                    Claim Order
                  </Button>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
