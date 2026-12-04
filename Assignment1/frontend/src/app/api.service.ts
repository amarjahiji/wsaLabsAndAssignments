import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import {
  AuthResponse, Discount, EarningsReport, Lookup, LookupType, Order, OrderStatus, Page, Product,
  ProductRequest, Quantity, Role, SummaryReport, TopProductsReport, User
} from './models';

type Params = Record<string, string | number | boolean | null | undefined>;

/** Turns an API error into a readable message, including validation field errors. */
export function errorMessage(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    const body = err.error;
    if (body?.fieldErrors) {
      return Object.entries(body.fieldErrors).map(([k, v]) => `${k}: ${v}`).join(', ');
    }
    if (body?.message) {
      return body.message;
    }
    if (err.status === 0) {
      return 'Cannot reach the server. Is the backend running?';
    }
    return `${err.status} ${err.statusText}`;
  }
  return 'Unexpected error';
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // Skips empty values so unused filters are not sent as query parameters.
  private params(values: Params): HttpParams {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(values)) {
      if (value !== null && value !== undefined && value !== '') {
        params = params.set(key, String(value));
      }
    }
    return params;
  }

  login(username: string, password: string) {
    return this.http.post<AuthResponse>('/api/auth/login', { username, password });
  }

  register(body: Record<string, string>) {
    return this.http.post<AuthResponse>('/api/auth/register', body);
  }

  lookups(type: LookupType) {
    return this.http.get<Lookup[]>(`/api/${type}`);
  }

  createLookup(type: LookupType, body: Partial<Lookup>) {
    return this.http.post<Lookup>(`/api/${type}`, body);
  }

  deleteLookup(type: LookupType, id: number) {
    return this.http.delete<void>(`/api/${type}/${id}`);
  }

  searchProducts(filters: Params) {
    return this.http.get<Page<Product>>('/api/products/search', { params: this.params(filters) });
  }

  product(id: number) {
    return this.http.get<Product>(`/api/products/${id}`);
  }

  quantity(id: number) {
    return this.http.get<Quantity>(`/api/products/${id}/quantity`);
  }

  createProduct(body: ProductRequest) {
    return this.http.post<Product>('/api/products', body);
  }

  updateProduct(id: number, body: ProductRequest) {
    return this.http.put<Product>(`/api/products/${id}`, body);
  }

  adjustStock(id: number, sizeId: number, colorId: number, adjustment: number) {
    return this.http.patch<Quantity>(`/api/products/${id}/stock`, { sizeId, colorId, adjustment });
  }

  deleteProduct(id: number) {
    return this.http.delete<{ message: string }>(`/api/products/${id}`);
  }

  productDiscounts(productId: number) {
    return this.http.get<Discount[]>(`/api/products/${productId}/discounts`);
  }

  createDiscount(productId: number, body: {
    percentage: number; description: string; startDate: string | null; endDate: string | null;
  }) {
    return this.http.post<Discount>(`/api/products/${productId}/discounts`, body);
  }

  updateDiscount(id: number, body: {
    percentage: number; description: string; startDate: string; endDate: string | null; active: boolean;
  }) {
    return this.http.put<Discount>(`/api/discounts/${id}`, body);
  }

  deleteDiscount(id: number) {
    return this.http.delete<void>(`/api/discounts/${id}`);
  }

  placeOrder(items: { productId: number; sizeId: number; colorId: number; quantity: number }[], shippingAddress: string) {
    return this.http.post<Order>('/api/orders', { items, shippingAddress });
  }

  myOrders() {
    return this.http.get<Order[]>('/api/orders/my');
  }

  cancelOrder(id: number) {
    return this.http.post<Order>(`/api/orders/${id}/cancel`, {});
  }

  orders(filters: Params) {
    return this.http.get<Page<Order>>('/api/orders', { params: this.params(filters) });
  }

  updateOrderStatus(id: number, status: OrderStatus) {
    return this.http.patch<Order>(`/api/orders/${id}/status`, { status });
  }

  earnings(period: string) {
    return this.http.get<EarningsReport>('/api/reports/earnings', { params: this.params({ period }) });
  }

  topProducts(limit: number) {
    return this.http.get<TopProductsReport>('/api/reports/top-products', { params: this.params({ limit }) });
  }

  summary() {
    return this.http.get<SummaryReport>('/api/reports/summary');
  }

  users() {
    return this.http.get<User[]>('/api/users');
  }

  roles() {
    return this.http.get<Role[]>('/api/roles');
  }

  createUser(body: { username: string; email: string; password: string; role: string }) {
    return this.http.post<User>('/api/users', body);
  }

  updateUser(id: number, body: { enabled?: boolean }) {
    return this.http.put<User>(`/api/users/${id}`, body);
  }

  deleteUser(id: number) {
    return this.http.delete<void>(`/api/users/${id}`);
  }
}
