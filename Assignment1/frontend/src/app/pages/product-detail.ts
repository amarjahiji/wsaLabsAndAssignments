import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../api.service';
import { AuthService } from '../auth.service';
import { CartService } from '../cart.service';
import { Discount, LookupRef, Product, Quantity, Variant } from '../models';

@Component({
  selector: 'app-product-detail',
  imports: [FormsModule, RouterLink, CurrencyPipe, DatePipe],
  template: `
    <p><a routerLink="/">&larr; Back to shop</a></p>
    @if (error()) { <p class="error">{{ error() }}</p> }
    @if (product(); as p) {
      <div class="card stack">
        <h1>{{ p.name }}</h1>
        <span class="muted">{{ p.brand.name }} · {{ p.category.name }} · {{ p.gender.name }}</span>
        @if (p.description) { <p>{{ p.description }}</p> }
        <div>
          @if (p.discountPercentage > 0) {
            <span class="strike">{{ p.price | currency: 'EUR' }}</span>
            <span class="price">{{ p.finalPrice | currency: 'EUR' }}</span>
            <span class="badge sale">-{{ p.discountPercentage }}%</span>
            @if (offerEnds(); as end) { <span class="muted">&nbsp;Offer ends {{ end | date }}</span> }
          } @else {
            <span class="price">{{ p.price | currency: 'EUR' }}</span>
          }
        </div>

        @if (!auth.isAdmin()) {
          <!-- Customers pick a size, then a color. Only combinations the product is sold in can be chosen. -->
          <div class="stack">
            <span class="muted">Size</span>
            <div class="row">
              @for (s of p.sizes; track s.id) {
                <button class="chip" [class.on]="sizeId === s.id" [disabled]="!hasStock(p, s.id, null)"
                        (click)="pickSize(p, s.id)">{{ s.name }}</button>
              }
            </div>
            <span class="muted">Color</span>
            <div class="row">
              @for (c of p.colors; track c.id) {
                <button class="chip" [class.on]="colorId === c.id" [disabled]="!hasStock(p, sizeId, c.id)"
                        (click)="colorId = c.id">{{ c.name }}</button>
              }
            </div>
          </div>
          <div class="row">
            @if (selected(p); as v) {
              @if (!v.inStock) {
                <span class="badge no">Out of stock</span>
              } @else if (v.availableQuantity <= 5) {
                <span class="badge sale">Only {{ v.availableQuantity }} left</span>
              } @else {
                <span class="badge ok">In stock</span>
              }
            } @else {
              <span class="muted">Choose a size and color</span>
            }
          </div>
          <div class="row">
            <input type="number" min="1" [max]="selected(p)?.availableQuantity ?? 1" [(ngModel)]="amount" style="width: 70px" />
            <button [disabled]="!selected(p)?.inStock" (click)="add(p)">Add to cart</button>
            @if (message()) { <span class="success">{{ message() }}</span> <a routerLink="/cart">View cart</a> }
          </div>
        } @else {
          <!-- Admins see the stock calculation and the discount history, which customers don't need. -->
          <span class="muted">SKU {{ p.sku }}</span>
          @if (quantity(); as q) {
            <h2>Real-time stock</h2>
            <table>
              <tr><th>Size / color</th><th>Initial</th><th>Sold</th><th>Current</th><th>Reserved (pending)</th><th>Available</th></tr>
              @for (v of q.variants; track v.size + v.color) {
                <tr>
                  <td>{{ v.size }} / {{ v.color }}</td>
                  <td>{{ v.initial_quantity }}</td><td>{{ v.sold_quantity }}</td><td>{{ v.current_quantity }}</td>
                  <td>{{ v.reserved_quantity }}</td><td>{{ v.available_quantity }}</td>
                </tr>
              }
              <tr>
                <th>Total</th>
                <th>{{ q.initial_quantity }}</th><th>{{ q.sold_quantity }}</th><th>{{ q.current_quantity }}</th>
                <th>{{ q.reserved_quantity }}</th><th>{{ q.available_quantity }}</th>
              </tr>
            </table>
            <div><button class="secondary" (click)="loadQuantity()">Refresh stock</button></div>
          }
          @if (discounts().length > 0) {
            <h2>Discount history</h2>
            <table>
              <tr><th>%</th><th>Description</th><th>From</th><th>To</th><th>Status</th></tr>
              @for (d of discounts(); track d.id) {
                <tr>
                  <td>{{ d.percentage }}%</td><td>{{ d.description }}</td><td>{{ d.startDate | date }}</td>
                  <td>{{ d.endDate ? (d.endDate | date) : 'open' }}</td>
                  <td>{{ d.currentlyActive ? 'Active' : 'Inactive' }}</td>
                </tr>
              }
            </table>
          }
        }
      </div>
    }
  `
})
export class ProductDetailPage implements OnInit {
  readonly id = input.required<string>();

  private readonly api = inject(ApiService);
  private readonly cart = inject(CartService);
  protected readonly auth = inject(AuthService);

  protected readonly product = signal<Product | null>(null);
  protected readonly quantity = signal<Quantity | null>(null);
  protected readonly discounts = signal<Discount[]>([]);
  protected readonly error = signal('');
  protected readonly message = signal('');
  protected amount = 1;
  protected sizeId: number | null = null;
  protected colorId: number | null = null;

  ngOnInit(): void {
    const id = Number(this.id());
    this.api.product(id).subscribe({
      next: p => {
        this.product.set(p);
        // Preselect the first size and color that is in stock.
        const first = p.variants.find(v => v.inStock) ?? p.variants[0];
        this.sizeId = first?.size.id ?? null;
        this.colorId = first?.color.id ?? null;
      },
      error: err => this.error.set(errorMessage(err))
    });
    // The discount list is public; customers only use it for the "Offer ends" date.
    this.api.productDiscounts(id).subscribe(d => this.discounts.set(d));
    if (this.auth.isAdmin()) {
      this.loadQuantity();
    }
  }

  loadQuantity(): void {
    this.api.quantity(Number(this.id())).subscribe(q => this.quantity.set(q));
  }

  /** End date of the discount in effect today, if it has one. */
  offerEnds(): string | null {
    const active = this.discounts().filter(d => d.currentlyActive);
    const best = active.sort((a, b) => b.percentage - a.percentage)[0];
    return best?.endDate ?? null;
  }

  /** Whether a size (and optionally a color) has a variant in stock. */
  hasStock(product: Product, sizeId: number | null, colorId: number | null): boolean {
    return product.variants.some(v => v.inStock && (sizeId === null || v.size.id === sizeId)
      && (colorId === null || v.color.id === colorId));
  }

  /** Picking a size keeps the color if that combination is in stock, otherwise switches to one that is. */
  pickSize(product: Product, sizeId: number): void {
    this.sizeId = sizeId;
    if (!this.hasStock(product, sizeId, this.colorId)) {
      this.colorId = product.variants.find(v => v.size.id === sizeId && v.inStock)?.color.id ?? null;
    }
  }

  selected(product: Product): Variant | undefined {
    return product.variants.find(v => v.size.id === this.sizeId && v.color.id === this.colorId);
  }

  add(product: Product): void {
    const variant = this.selected(product);
    if (!variant) {
      return;
    }
    this.cart.add(product, variant, Math.max(1, Number(this.amount) || 1));
    this.message.set(`Added ${variant.size.name} / ${variant.color.name} to cart`);
  }
}
