import { CurrencyPipe, KeyValuePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../../api.service';
import { EarningsReport, SummaryReport, TopProductsReport } from '../../models';

@Component({
  selector: 'app-admin-reports',
  imports: [FormsModule, CurrencyPipe, KeyValuePipe],
  template: `
    @if (error()) { <p class="error">{{ error() }}</p> }
    @if (summary(); as s) {
      <div class="grid">
        <div class="card"><div class="muted">Total revenue</div><strong>{{ s.totalRevenue | currency: 'EUR' }}</strong></div>
        <div class="card"><div class="muted">Orders</div><strong>{{ s.totalOrders }}</strong></div>
        <div class="card"><div class="muted">Active products</div><strong>{{ s.activeProducts }}</strong></div>
        <div class="card"><div class="muted">Clients</div><strong>{{ s.totalClients }}</strong></div>
      </div>
      <p class="muted">
        @for (entry of s.ordersByStatus | keyvalue; track entry.key) { {{ entry.key }}: {{ entry.value }} &nbsp; }
      </p>
      @if (s.lowStockProducts.length > 0) {
        <p><strong>Low stock:</strong>
          @for (p of s.lowStockProducts; track p.productId + p.size + p.color) { {{ p.name }} {{ p.size }} / {{ p.color }} ({{ p.availableQuantity }}) &nbsp; }
        </p>
      }
    }

    <h2>Earnings</h2>
    <div class="row">
      <select [(ngModel)]="period" (ngModelChange)="loadEarnings()">
        <option value="daily">Daily (last 30 days)</option>
        <option value="monthly">Monthly (last 12 months)</option>
      </select>
      @if (earnings(); as e) {
        <span>Revenue <strong>{{ e.totalRevenue | currency: 'EUR' }}</strong> · {{ e.totalOrders }} orders ·
          avg {{ e.averageOrderValue | currency: 'EUR' }}</span>
      }
    </div>
    @if (earnings(); as e) {
      <table style="margin-top: 8px">
        <tr><th>Period</th><th>Orders</th><th>Items</th><th>Revenue</th><th style="width: 40%"></th></tr>
        @for (row of e.entries; track row.period) {
          @if (row.orders > 0 || period === 'monthly') {
            <tr>
              <td>{{ row.period }}</td><td>{{ row.orders }}</td><td>{{ row.itemsSold }}</td>
              <td>{{ row.revenue | currency: 'EUR' }}</td>
              <td><div class="bar" [style.width.%]="maxRevenue() ? (row.revenue / maxRevenue()) * 100 : 0"></div></td>
            </tr>
          }
        }
      </table>
      <p class="muted">Days without sales are hidden in the daily view.</p>
    }

    <h2>Top-selling products (last 30 days)</h2>
    @if (top(); as t) {
      <table>
        <tr><th>#</th><th>Product</th><th>SKU</th><th>Units sold</th><th>Revenue</th></tr>
        @for (p of t.products; track p.productId; let i = $index) {
          <tr><td>{{ i + 1 }}</td><td>{{ p.name }}</td><td>{{ p.sku }}</td><td>{{ p.unitsSold }}</td>
            <td>{{ p.revenue | currency: 'EUR' }}</td></tr>
        }
      </table>
    }
  `
})
export class AdminReports implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly summary = signal<SummaryReport | null>(null);
  protected readonly earnings = signal<EarningsReport | null>(null);
  protected readonly top = signal<TopProductsReport | null>(null);
  protected readonly error = signal('');
  protected readonly maxRevenue = computed(() => Math.max(0, ...(this.earnings()?.entries.map(e => e.revenue) ?? [])));
  protected period = 'daily';

  ngOnInit(): void {
    this.api.summary().subscribe({ next: s => this.summary.set(s), error: err => this.error.set(errorMessage(err)) });
    this.api.topProducts(10).subscribe(t => this.top.set(t));
    this.loadEarnings();
  }

  loadEarnings(): void {
    this.api.earnings(this.period).subscribe({
      next: e => this.earnings.set(e),
      error: err => this.error.set(errorMessage(err))
    });
  }
}
