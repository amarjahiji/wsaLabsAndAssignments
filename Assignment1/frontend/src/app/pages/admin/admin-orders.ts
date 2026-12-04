import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../../api.service';
import { Order, OrderStatus, Page } from '../../models';

// Mirrors OrderStatus.canTransitionTo in the backend, so only valid status buttons are shown.
const NEXT: Record<OrderStatus, OrderStatus[]> = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
  DELIVERED: [],
  CANCELLED: []
};

@Component({
  selector: 'app-admin-orders',
  imports: [FormsModule, CurrencyPipe, DatePipe],
  template: `
    <div class="row">
      <label>Status
        <select [(ngModel)]="status" (ngModelChange)="load(0)">
          <option value="">All</option>
          @for (s of statuses; track s) { <option [value]="s">{{ s }}</option> }
        </select>
      </label>
    </div>
    @if (error()) { <p class="error">{{ error() }}</p> }
    @if (page(); as p) {
      <p class="muted">{{ p.totalElements }} orders</p>
      <table>
        <tr><th>#</th><th>Date</th><th>Client</th><th>Items</th><th>Total</th><th>Status</th><th>Change status</th></tr>
        @for (o of p.content; track o.id) {
          <tr>
            <td>{{ o.id }}</td>
            <td>{{ o.createdAt | date: 'short' }}</td>
            <td>{{ o.clientName }}</td>
            <td>
              @for (i of o.items; track i.id) { <div>{{ i.quantity }} × {{ i.productName }} ({{ i.size }} / {{ i.color }})</div> }
            </td>
            <td>{{ o.totalAmount | currency: 'EUR' }}</td>
            <td><span class="badge">{{ o.status }}</span></td>
            <td>
              @for (next of nextStatuses(o.status); track next) {
                <button class="secondary" style="margin: 2px" (click)="update(o, next)">{{ next }}</button>
              }
            </td>
          </tr>
        }
      </table>
      @if (p.totalPages > 1) {
        <div class="row" style="margin-top: 12px">
          <button class="secondary" [disabled]="p.page === 0" (click)="load(p.page - 1)">Previous</button>
          <span>Page {{ p.page + 1 }} of {{ p.totalPages }}</span>
          <button class="secondary" [disabled]="p.page + 1 >= p.totalPages" (click)="load(p.page + 1)">Next</button>
        </div>
      }
    }
  `
})
export class AdminOrders implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly page = signal<Page<Order> | null>(null);
  protected readonly error = signal('');
  protected readonly statuses: OrderStatus[] = ['PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED'];
  protected status = '';

  ngOnInit(): void {
    this.load(0);
  }

  load(page: number): void {
    this.api.orders({ status: this.status, page, page_size: 20 }).subscribe({
      next: p => this.page.set(p),
      error: err => this.error.set(errorMessage(err))
    });
  }

  nextStatuses(status: OrderStatus): OrderStatus[] {
    return NEXT[status];
  }

  update(order: Order, status: OrderStatus): void {
    this.api.updateOrderStatus(order.id, status).subscribe({
      next: () => this.load(this.page()?.page ?? 0),
      error: err => this.error.set(errorMessage(err))
    });
  }
}
