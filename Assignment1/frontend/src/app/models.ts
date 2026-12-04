export interface LookupRef {
  id: number;
  name: string;
  slug: string;
}

export interface Lookup extends LookupRef {
  description?: string;
  hexCode?: string;
  sortOrder?: number;
}

export type LookupType = 'genders' | 'categories' | 'brands' | 'sizes' | 'colors';

export interface Product {
  id: number;
  sku: string;
  name: string;
  description: string;
  price: number;
  discountPercentage: number;
  finalPrice: number;
  gender: LookupRef;
  category: LookupRef;
  brand: LookupRef;
  /** Distinct sizes and colors, and every size and color combination with its own stock. */
  sizes: LookupRef[];
  colors: LookupRef[];
  variants: Variant[];
  /** Totals over all variants. */
  initialQuantity: number;
  soldQuantity: number;
  currentQuantity: number;
  availableQuantity: number;
  inStock: boolean;
  imageUrl: string | null;
  active: boolean;
  createdAt: string;
}

export interface Variant {
  id: number;
  size: LookupRef;
  color: LookupRef;
  initialQuantity: number;
  soldQuantity: number;
  currentQuantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  inStock: boolean;
}

export interface VariantRequest {
  sizeId: number;
  colorId: number;
  initialQuantity: number;
}

export interface ProductRequest {
  sku: string;
  name: string;
  description: string;
  price: number;
  genderId: number;
  categoryId: number;
  brandId: number;
  variants: VariantRequest[];
  imageUrl: string | null;
  active: boolean;
}

export interface Page<T> {
  content: T[];
  page: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
}

export interface Quantity {
  product_id: number;
  name: string;
  initial_quantity: number;
  sold_quantity: number;
  current_quantity: number;
  reserved_quantity: number;
  available_quantity: number;
  in_stock: boolean;
  variants: {
    size: string;
    color: string;
    initial_quantity: number;
    sold_quantity: number;
    current_quantity: number;
    reserved_quantity: number;
    available_quantity: number;
    in_stock: boolean;
  }[];
}

export interface User {
  id: number;
  username: string;
  email: string;
  role: string;
  enabled: boolean;
  createdAt: string;
}

export interface Role {
  id: number;
  name: string;
  description: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface OrderItem {
  id: number;
  productId: number;
  productName: string;
  sku: string;
  size: string;
  color: string;
  quantity: number;
  unitPrice: number;
  discountPercentage: number;
  lineTotal: number;
}

export type OrderStatus = 'PENDING' | 'CONFIRMED' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED';

export interface Order {
  id: number;
  clientId: number;
  clientName: string;
  status: OrderStatus;
  totalAmount: number;
  itemCount: number;
  shippingAddress: string;
  createdAt: string;
  updatedAt: string;
  items: OrderItem[];
}

export interface Discount {
  id: number;
  productId: number;
  productName: string;
  percentage: number;
  originalPrice: number;
  discountedPrice: number;
  description: string;
  startDate: string;
  endDate: string | null;
  active: boolean;
  currentlyActive: boolean;
}

export interface EarningsReport {
  period: string;
  from: string;
  to: string;
  totalOrders: number;
  totalItemsSold: number;
  totalRevenue: number;
  averageOrderValue: number;
  entries: { period: string; orders: number; itemsSold: number; revenue: number }[];
}

export interface TopProductsReport {
  from: string;
  to: string;
  limit: number;
  products: { productId: number; name: string; sku: string; unitsSold: number; revenue: number }[];
}

export interface SummaryReport {
  totalRevenue: number;
  totalOrders: number;
  ordersByStatus: Record<string, number>;
  activeProducts: number;
  totalClients: number;
  lowStockProducts: { productId: number; name: string; sku: string; size: string; color: string; availableQuantity: number }[];
}

export interface CartItem {
  /** productId-sizeId-colorId: one cart line per size and color. */
  key: string;
  productId: number;
  sizeId: number;
  colorId: number;
  size: string;
  color: string;
  name: string;
  unitPrice: number;
  quantity: number;
  maxQuantity: number;
}
