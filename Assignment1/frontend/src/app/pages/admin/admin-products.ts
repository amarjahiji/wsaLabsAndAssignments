import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../../api.service';
import { AuthService } from '../../auth.service';
import { Lookup, Product, ProductRequest } from '../../models';

@Component({
  selector: 'app-admin-products',
  imports: [FormsModule, CurrencyPipe],
  template: `
    @if (error()) { <p class="error">{{ error() }}</p> }
    @if (message()) { <p class="success">{{ message() }}</p> }

    <div class="card">
      <strong>{{ editingId() ? 'Edit product #' + editingId() : 'New product' }}</strong>
      <div class="form" style="margin-top: 8px">
        <label>SKU <input [(ngModel)]="form.sku" /></label>
        <label>Name <input [(ngModel)]="form.name" /></label>
        <label>Price € <input type="number" min="0" step="0.01" [(ngModel)]="form.price" /></label>
        <label>Initial quantity <input type="number" min="0" [(ngModel)]="form.initialQuantity" /></label>
        <label>Gender <select [(ngModel)]="form.genderId">
          @for (o of genders(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select></label>
        <label>Category <select [(ngModel)]="form.categoryId">
          @for (o of categories(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select></label>
        <label>Brand <select [(ngModel)]="form.brandId">
          @for (o of brands(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select></label>
        <label>Size <select [(ngModel)]="form.sizeId">
          @for (o of sizes(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select></label>
        <label>Color <select [(ngModel)]="form.colorId">
          @for (o of colors(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select></label>
        <label>Active <select [(ngModel)]="form.active">
          <option [ngValue]="true">Yes</option><option [ngValue]="false">No</option></select></label>
      </div>
      <label class="stack" style="margin-top: 8px">Description <textarea rows="2" [(ngModel)]="form.description"></textarea></label>
      <div class="row" style="margin-top: 8px">
        <button (click)="save()">{{ editingId() ? 'Save changes' : 'Create product' }}</button>
        @if (editingId()) { <button class="secondary" (click)="resetForm()">Cancel</button> }
      </div>
    </div>

    <h2>Products ({{ products().length }})</h2>
    <table>
      <tr><th>SKU</th><th>Name</th><th>Price</th><th>Stock</th><th>Adjust stock</th>
        @if (auth.isAdmin()) { <th>Discount</th> }<th></th></tr>
      @for (p of products(); track p.id) {
        <tr [style.opacity]="p.active ? 1 : 0.5">
          <td>{{ p.sku }}</td>
          <td>{{ p.name }} @if (!p.active) { <span class="badge">inactive</span> }</td>
          <td>
            {{ p.finalPrice | currency: 'EUR' }}
            @if (p.discountPercentage > 0) { <span class="badge sale">-{{ p.discountPercentage }}%</span> }
          </td>
          <td>{{ p.availableQuantity }} / {{ p.initialQuantity }}<br /><span class="muted">sold {{ p.soldQuantity }}</span></td>
          <td>
            <div class="row">
              <input type="number" [(ngModel)]="adjustments[p.id]" style="width: 70px" placeholder="+/-" />
              <button class="secondary" (click)="adjust(p)">Apply</button>
            </div>
          </td>
          @if (auth.isAdmin()) {
            <td>
              <div class="row">
                <input type="number" min="1" max="99" [(ngModel)]="discounts[p.id]" style="width: 60px" placeholder="%" />
                <button class="secondary" (click)="discount(p)">Apply</button>
              </div>
            </td>
          }
          <td>
            <div class="row">
              <button class="link" (click)="edit(p)">Edit</button>
              @if (auth.canManageOrders()) { <button class="link" (click)="remove(p)">Delete</button> }
            </div>
          </td>
        </tr>
      }
    </table>
  `
})
export class AdminProducts implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly auth = inject(AuthService);

  protected readonly products = signal<Product[]>([]);
  protected readonly genders = signal<Lookup[]>([]);
  protected readonly categories = signal<Lookup[]>([]);
  protected readonly brands = signal<Lookup[]>([]);
  protected readonly sizes = signal<Lookup[]>([]);
  protected readonly colors = signal<Lookup[]>([]);
  protected readonly editingId = signal<number | null>(null);
  protected readonly error = signal('');
  protected readonly message = signal('');

  protected form: ProductRequest = this.emptyForm();
  protected adjustments: Record<number, number | null> = {};
  protected discounts: Record<number, number | null> = {};

  ngOnInit(): void {
    this.api.lookups('genders').subscribe(v => this.genders.set(v));
    this.api.lookups('categories').subscribe(v => this.categories.set(v));
    this.api.lookups('brands').subscribe(v => this.brands.set(v));
    this.api.lookups('sizes').subscribe(v => this.sizes.set(v));
    this.api.lookups('colors').subscribe(v => this.colors.set(v));
    this.load();
  }

  load(): void {
    this.api.searchProducts({ include_inactive: true, page_size: 100 }).subscribe({
      next: page => this.products.set(page.content),
      error: err => this.fail(err)
    });
  }

  save(): void {
    const id = this.editingId();
    const request = id ? this.api.updateProduct(id, this.form) : this.api.createProduct(this.form);
    request.subscribe({
      next: p => {
        this.ok(`Saved "${p.name}"`);
        this.resetForm();
        this.load();
      },
      error: err => this.fail(err)
    });
  }

  edit(p: Product): void {
    this.editingId.set(p.id);
    this.form = {
      sku: p.sku, name: p.name, description: p.description, price: p.price, initialQuantity: p.initialQuantity,
      genderId: p.gender.id, categoryId: p.category.id, brandId: p.brand.id, sizeId: p.size.id,
      colorId: p.color.id, imageUrl: p.imageUrl, active: p.active
    };
    window.scrollTo({ top: 0 });
  }

  resetForm(): void {
    this.editingId.set(null);
    this.form = this.emptyForm();
  }

  adjust(p: Product): void {
    const value = Number(this.adjustments[p.id]);
    if (!value) {
      return;
    }
    this.api.adjustStock(p.id, value).subscribe({
      next: q => {
        this.ok(`Stock of "${p.name}" is now ${q.initial_quantity} (available ${q.available_quantity})`);
        this.adjustments[p.id] = null;
        this.load();
      },
      error: err => this.fail(err)
    });
  }

  discount(p: Product): void {
    const value = Number(this.discounts[p.id]);
    if (!value) {
      return;
    }
    this.api.createDiscount(p.id, { percentage: value, description: 'Admin discount', endDate: null }).subscribe({
      next: d => {
        this.ok(`${d.percentage}% discount applied to "${p.name}"`);
        this.discounts[p.id] = null;
        this.load();
      },
      error: err => this.fail(err)
    });
  }

  remove(p: Product): void {
    if (!confirm(`Delete "${p.name}"?`)) {
      return;
    }
    this.api.deleteProduct(p.id).subscribe({
      next: r => {
        this.ok(r.message);
        this.load();
      },
      error: err => this.fail(err)
    });
  }

  private ok(text: string): void {
    this.error.set('');
    this.message.set(text);
  }

  private fail(err: unknown): void {
    this.message.set('');
    this.error.set(errorMessage(err));
  }

  private emptyForm(): ProductRequest {
    return {
      sku: '', name: '', description: '', price: 0, initialQuantity: 0, genderId: 1, categoryId: 1,
      brandId: 1, sizeId: 1, colorId: 1, imageUrl: null, active: true
    };
  }
}
