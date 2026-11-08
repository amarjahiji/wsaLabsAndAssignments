import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../api.service';
import { AuthService } from '../auth.service';
import { CartService } from '../cart.service';
import { Discount, Product, Quantity } from '../models';

@Component({
  selector: 'app-product-detail',
  imports: [FormsModule, RouterLink, CurrencyPipe, DatePipe],
  template: `
    <p><a routerLink="/">&larr; Back to shop</a></p>
    @if (error()) { <p class="error">{{ error() }}</p> }
    @if (product(); as p) {
      <div class="card stack">
        <h1>{{ p.name }}</h1>
        <span class="muted">SKU {{ p.sku }}</span>
        <p>{{ p.description }}</p>
        <table>
          <tr><th>Brand</th><td>{{ p.brand.name }}</td><th>Category</th><td>{{ p.category.name }}</td></tr>
          <tr><th>Gender</th><td>{{ p.gender.name }}</td><th>Size</th><td>{{ p.size.name }}</td></tr>
          <tr><th>Color</th><td>{{ p.color.name }}</td><th>Price</th>
            <td>
              @if (p.discountPercentage > 0) {
                <span class="strike">{{ p.price | currency: 'EUR' }}</span>
                <span class="price">{{ p.finalPrice | currency: 'EUR' }}</span>
                <span class="badge sale">-{{ p.discountPercentage }}%</span>
              } @else {
                <span class="price">{{ p.price | currency: 'EUR' }}</span>
              }
            </td>
          </tr>
        </table>

        @if (quantity(); as q) {
          <h2>Real-time stock</h2>
          <table>
            <tr><th>Initial</th><th>Sold</th><th>Current</th><th>Reserved (pending)</th><th>Available</th></tr>
            <tr>
              <td>{{ q.initial_quantity }}</td><td>{{ q.sold_quantity }}</td><td>{{ q.current_quantity }}</td>
              <td>{{ q.reserved_quantity }}</td><td>{{ q.available_quantity }}</td>
            </tr>
          </table>
          <div><button class="secondary" (click)="loadQuantity()">Refresh stock</button></div>
        }

        @if (discounts().length > 0) {
          <h2>Discounts</h2>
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

        @if (!auth.isStaff()) {
          <div class="row" style="margin-top: 12px">
            <input type="number" min="1" [max]="p.availableQuantity" [(ngModel)]="amount" style="width: 80px" />
            <button [disabled]="!p.inStock" (click)="add(p)">Add to cart</button>
            @if (message()) { <span class="success">{{ message() }}</span> }
          </div>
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

  ngOnInit(): void {
    const id = Number(this.id());
    this.api.product(id).subscribe({
      next: p => this.product.set(p),
      error: err => this.error.set(errorMessage(err))
    });
    this.api.productDiscounts(id).subscribe(d => this.discounts.set(d));
    this.loadQuantity();
  }

  loadQuantity(): void {
    this.api.quantity(Number(this.id())).subscribe(q => this.quantity.set(q));
  }

  add(product: Product): void {
    this.cart.add(product, Math.max(1, Number(this.amount) || 1));
    this.message.set('Added to cart');
  }
}
