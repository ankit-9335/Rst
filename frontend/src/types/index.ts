export enum Role {
  CUSTOMER = 'CUSTOMER',
  OWNER = 'OWNER',
  DELIVERY_PARTNER = 'DELIVERY_PARTNER',
  ADMIN = 'ADMIN',
  STAFF = 'STAFF'
}

export interface User {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  phone: string;
  role: Role;
}

export interface ApiResponse<T> {
  data: T;
  message?: string;
}

export interface PagedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export interface Category {
  id: number;
  name: string;
  description?: string;
  imageUrl?: string;
  sortOrder: number;
}

export interface Food {
  id: number;
  name: string;
  description: string;
  basePrice: number;
  discountPercent: number;
  imageUrl?: string;
  isVegetarian: boolean;
  isAvailable: boolean;
  preparationTimeMinutes: number;
  category: Category;
}

export interface CartItem {
  id: string;
  food: Food;
  quantity: number;
  variant?: string;
  addons?: any[];
  specialInstructions?: string;
}

export interface Cart {
  id: string;
  items: CartItem[];
  restaurantId?: number;
}

export enum OrderStatus {
  PENDING = 'PENDING',
  CONFIRMED = 'CONFIRMED',
  PREPARING = 'PREPARING',
  READY_FOR_PICKUP = 'READY_FOR_PICKUP',
  OUT_FOR_DELIVERY = 'OUT_FOR_DELIVERY',
  DELIVERED = 'DELIVERED',
  CANCELLED = 'CANCELLED'
}

export enum OrderType {
  DELIVERY = 'DELIVERY',
  PICKUP = 'PICKUP',
  DINE_IN = 'DINE_IN'
}

export interface Address {
  street: string;
  city: string;
  state: string;
  zipCode: string;
}

export interface Order {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  orderType: OrderType;
  items: any[];
  subtotal: number;
  discountAmount: number;
  deliveryFee: number;
  totalAmount: number;
  placedAt: string;
  deliveryAddress?: Address;
}

export interface Review {
  id: number;
  rating: number;
  comment: string;
}

export interface Notification {
  id: number;
  message: string;
  read: boolean;
}
