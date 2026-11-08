import { Injectable, computed, signal } from '@angular/core';
import { CartItem, Product } from './models';

const STORAGE_KEY = 'webstore.cart';

@Injectable({ providedIn: 'root' })
export class CartService {
  readonly items = signal<CartItem[]>(this.load());
  readonly count = computed(() => this.items().reduce((sum, i) => sum + i.quantity, 0));
  readonly total = computed(() => this.items().reduce((sum, i) => sum + i.quantity * i.unitPrice, 0));

  /** Quantities are capped at the available stock; the backend checks stock again when the order is placed. */
  add(product: Product, quantity = 1): void {
    const items = [...this.items()];
    const existing = items.find(i => i.productId === product.id);
    if (existing) {
      existing.quantity = Math.min(existing.quantity + quantity, product.availableQuantity);
      existing.maxQuantity = product.availableQuantity;
    } else {
      items.push({
        productId: product.id,
        name: product.name,
        unitPrice: product.finalPrice,
        quantity: Math.min(quantity, product.availableQuantity),
        maxQuantity: product.availableQuantity
      });
    }
    this.save(items);
  }

  setQuantity(productId: number, quantity: number): void {
    this.save(this.items().map(i => i.productId === productId
      ? { ...i, quantity: Math.max(1, Math.min(quantity, i.maxQuantity)) }
      : i));
  }

  remove(productId: number): void {
    this.save(this.items().filter(i => i.productId !== productId));
  }

  clear(): void {
    this.save([]);
  }

  private save(items: CartItem[]): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
    this.items.set(items);
  }

  private load(): CartItem[] {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEY) ?? '[]') as CartItem[];
    } catch {
      return [];
    }
  }
}
