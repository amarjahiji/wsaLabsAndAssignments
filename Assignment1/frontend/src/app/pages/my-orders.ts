import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { ApiService, errorMessage } from '../api.service';
import { Order } from '../models';

@Component({
  selector: 'app-my-orders',
  imports: [CurrencyPipe, DatePipe],
  template: `
    <h1>My orders</h1>
    @if (placed()) { <p class="success">Order #{{ placed() }} was placed successfully.</p> }
    @if (error()) { <p class="error">{{ error() }}</p> }
    @for (order of orders(); track order.id) {
      <div class="card stack" style="margin-bottom: 12px">
        <div class="row">
          <strong>Order #{{ order.id }}</strong>
          <span class="badge">{{ order.status }}</span>
          <span class="muted">{{ order.createdAt | date: 'medium' }}</span>
          <span class="price">{{ order.totalAmount | currency: 'EUR' }}</span>
          @if (order.status === 'PENDING') {
            <button class="secondary" (click)="cancel(order)">Cancel</button>
          }
        </div>
        <table>
          <tr><th>Product</th><th>Qty</th><th>Unit price</th><th>Discount</th><th>Total</th></tr>
          @for (item of order.items; track item.id) {
            <tr>
              <td>{{ item.productName }} <span class="muted">{{ item.size }} / {{ item.color }}</span></td><td>{{ item.quantity }}</td>
              <td>{{ item.unitPrice | currency: 'EUR' }}</td><td>{{ item.discountPercentage }}%</td>
              <td>{{ item.lineTotal | currency: 'EUR' }}</td>
            </tr>
          }
        </table>
        <span class="muted">Ship to: {{ order.shippingAddress }}</span>
      </div>
    } @empty {
      <p>You have not placed any orders yet.</p>
    }
  `
})
export class MyOrdersPage implements OnInit {
  readonly placed = input<string>();

  private readonly api = inject(ApiService);
  protected readonly orders = signal<Order[]>([]);
  protected readonly error = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.myOrders().subscribe({
      next: orders => this.orders.set(orders),
      error: err => this.error.set(errorMessage(err))
    });
  }

  cancel(order: Order): void {
    this.api.cancelOrder(order.id).subscribe({
      next: () => this.load(),
      error: err => this.error.set(errorMessage(err))
    });
  }
}
