import { Injectable, computed, signal } from '@angular/core';
import { CartItem, Product, Variant } from './models';

const STORAGE_KEY = 'webstore.cart';

@Injectable({ providedIn: 'root' })
export class CartService {
  readonly items = signal<CartItem[]>(this.load());
  readonly count = computed(() => this.items().reduce((sum, i) => sum + i.quantity, 0));
  readonly total = computed(() => this.items().reduce((sum, i) => sum + i.quantity * i.unitPrice, 0));

  /**
   * Adds one size and color of a product. Quantities are capped at that variant's available stock;
   * the backend checks stock again when the order is placed.
   */
  add(product: Product, variant: Variant, quantity = 1): void {
    const items = [...this.items()];
    const key = `${product.id}-${variant.size.id}-${variant.color.id}`;
    const existing = items.find(i => i.key === key);
    if (existing) {
      existing.quantity = Math.min(existing.quantity + quantity, variant.availableQuantity);
      existing.maxQuantity = variant.availableQuantity;
    } else {
      items.push({
        key,
        productId: product.id,
        sizeId: variant.size.id,
        colorId: variant.color.id,
        size: variant.size.name,
        color: variant.color.name,
        name: product.name,
        unitPrice: product.finalPrice,
        quantity: Math.min(quantity, variant.availableQuantity),
        maxQuantity: variant.availableQuantity
      });
    }
    this.save(items);
  }

  setQuantity(key: string, quantity: number): void {
    this.save(this.items().map(i => i.key === key
      ? { ...i, quantity: Math.max(1, Math.min(quantity, i.maxQuantity)) }
      : i));
  }

  remove(key: string): void {
    this.save(this.items().filter(i => i.key !== key));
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
      const items = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? '[]') as CartItem[];
      // Lines saved before products had sizes and colors have no key; drop them.
      return items.filter(i => i.key);
    } catch {
      return [];
    }
  }
}
