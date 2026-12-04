import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable, forkJoin, map, of, switchMap } from 'rxjs';
import { ApiService, errorMessage } from '../../api.service';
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
        <label>Gender <select [(ngModel)]="form.genderId">
          @for (o of genders(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select></label>
        <label>Category <select [(ngModel)]="form.categoryId">
          @for (o of categories(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select></label>
        <label>Brand <select [(ngModel)]="form.brandId">
          @for (o of brands(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select></label>
        <label>Active <select [(ngModel)]="form.active">
          <option [ngValue]="true">Yes</option><option [ngValue]="false">No</option></select></label>
      </div>
      <div class="stack" style="margin-top: 8px">
        <strong>Sizes and colors</strong>
        <span class="muted">Each size and color combination has its own stock.</span>
        @for (v of form.variants; track $index) {
          <div class="row">
            <select [(ngModel)]="v.sizeId">
              @for (o of sizes(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select>
            <select [(ngModel)]="v.colorId">
              @for (o of colors(); track o.id) { <option [ngValue]="o.id">{{ o.name }}</option> }</select>
            <label>Quantity <input type="number" min="0" [(ngModel)]="v.initialQuantity" style="width: 80px" /></label>
            @if (form.variants.length > 1) { <button class="link" (click)="removeVariantRow($index)">Remove</button> }
          </div>
        }
        <div><button class="secondary" (click)="addVariantRow()">Add size / color</button></div>
      </div>
      <label class="stack" style="margin-top: 8px">Description <textarea rows="2" [(ngModel)]="form.description"></textarea></label>
      <div class="row" style="margin-top: 8px">
        <button (click)="save()">{{ editingId() ? 'Save changes' : 'Create product' }}</button>
        @if (editingId()) { <button class="secondary" (click)="resetForm()">Cancel</button> }
      </div>
    </div>

    <h2>Products ({{ products().length }})</h2>
    <table class="products">
      <tr><th>Product</th><th>Price</th><th>Stock (available / initial)</th><th></th></tr>
      @for (p of products(); track p.id) {
        <tr [class.inactive]="!p.active">
          <td>
            <strong>{{ p.name }}</strong> @if (!p.active) { <span class="badge">inactive</span> }
            <div class="muted">{{ p.sku }}</div>
          </td>
          <td>
            {{ p.finalPrice | currency: 'EUR' }}
            @if (p.discountPercentage > 0) {
              <div><span class="badge sale">-{{ p.discountPercentage }}%</span> <span class="strike muted">{{ p.price | currency: 'EUR' }}</span></div>
            }
          </td>
          <td>
            <strong>{{ p.availableQuantity }} / {{ p.initialQuantity }}</strong> <span class="muted">&nbsp;· {{ p.soldQuantity }} sold</span>
            @if (p.variants.length > 1) {
              @for (v of p.variants; track v.id) {
                <div class="muted">{{ v.size.name }} / {{ v.color.name }}: {{ v.availableQuantity }} / {{ v.initialQuantity }}</div>
              }
            } @else if (p.variants.length === 1) {
              <div class="muted">{{ p.variants[0].size.name }} / {{ p.variants[0].color.name }}</div>
            }
          </td>
          <td class="actions">
            <button class="link" [class.on]="isOpen(p, 'stock')" (click)="toggle(p, 'stock')">Stock</button>
            <button class="link" [class.on]="isOpen(p, 'discount')" (click)="toggle(p, 'discount')">Discount</button>
            <button class="link" (click)="edit(p)">Edit</button>
            <button class="link danger" (click)="remove(p)">Delete</button>
          </td>
        </tr>
        @if (isOpen(p, 'stock')) {
          <tr class="panel">
            <td colspan="4">
              <div class="row">
                <strong>Adjust stock</strong>
                <select [(ngModel)]="adjustVariant[p.id]">
                  @for (v of p.variants; track v.id) { <option [ngValue]="v.id">{{ v.size.name }} / {{ v.color.name }}</option> }
                </select>
                <input type="number" [(ngModel)]="adjustments[p.id]" style="width: 110px" placeholder="+20 or -5" />
                <button (click)="adjust(p)">Apply</button>
                <button class="link" (click)="panel.set(null)">Cancel</button>
              </div>
            </td>
          </tr>
        }
        @if (isOpen(p, 'discount')) {
          <tr class="panel">
            <td colspan="4">
              <div class="row">
                <strong>Discount</strong>
                <label class="inline">% <input type="number" min="1" max="99" [(ngModel)]="discounts[p.id]" style="width: 70px" /></label>
                <label class="inline">From <input type="date" [(ngModel)]="discountFrom[p.id]" /></label>
                <label class="inline">To <input type="date" [(ngModel)]="discountTo[p.id]" /></label>
                <button (click)="discount(p)">Apply</button>
                @if (p.discountPercentage > 0) {
                  <button class="secondary" (click)="removeDiscount(p)">Remove current -{{ p.discountPercentage }}%</button>
                }
                <button class="link" (click)="panel.set(null)">Cancel</button>
              </div>
              <div class="muted" style="margin-top: 6px">
                Empty From starts today, empty To has no end date. Applying replaces the current discount; a future From keeps the
                current one until then.
              </div>
            </td>
          </tr>
        }
      }
    </table>
  `
})
export class AdminProducts implements OnInit {
  private readonly api = inject(ApiService);

  protected readonly products = signal<Product[]>([]);
  protected readonly genders = signal<Lookup[]>([]);
  protected readonly categories = signal<Lookup[]>([]);
  protected readonly brands = signal<Lookup[]>([]);
  protected readonly sizes = signal<Lookup[]>([]);
  protected readonly colors = signal<Lookup[]>([]);
  protected readonly editingId = signal<number | null>(null);
  // The one inline panel (stock or discount) that is open under a product row, if any.
  protected readonly panel = signal<{ id: number; kind: 'stock' | 'discount' } | null>(null);
  protected readonly error = signal('');
  protected readonly message = signal('');

  protected form: ProductRequest = this.emptyForm();
  protected adjustments: Record<number, number | null> = {};
  // The variant (size and color) whose stock the Adjust stock column changes, per product.
  protected adjustVariant: Record<number, number> = {};
  protected discounts: Record<number, number | null> = {};
  // Optional date range per product. Empty From means today, empty To means no end date.
  protected discountFrom: Record<number, string> = {};
  protected discountTo: Record<number, string> = {};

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
      next: page => {
        this.products.set(page.content);
        for (const p of page.content) {
          if (!p.variants.some(v => v.id === this.adjustVariant[p.id]) && p.variants.length > 0) {
            this.adjustVariant[p.id] = p.variants[0].id;
          }
        }
      },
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
      sku: p.sku, name: p.name, description: p.description, price: p.price,
      genderId: p.gender.id, categoryId: p.category.id, brandId: p.brand.id,
      variants: p.variants.map(v => ({ sizeId: v.size.id, colorId: v.color.id, initialQuantity: v.initialQuantity })),
      imageUrl: p.imageUrl, active: p.active
    };
    window.scrollTo({ top: 0 });
  }

  addVariantRow(): void {
    this.form.variants.push({ sizeId: this.sizes()[0]?.id ?? 1, colorId: this.colors()[0]?.id ?? 1, initialQuantity: 0 });
  }

  removeVariantRow(index: number): void {
    this.form.variants.splice(index, 1);
  }

  resetForm(): void {
    this.editingId.set(null);
    this.form = this.emptyForm();
  }

  isOpen(p: Product, kind: 'stock' | 'discount'): boolean {
    const open = this.panel();
    return open !== null && open.id === p.id && open.kind === kind;
  }

  toggle(p: Product, kind: 'stock' | 'discount'): void {
    this.panel.set(this.isOpen(p, kind) ? null : { id: p.id, kind });
  }

  adjust(p: Product): void {
    const value = Number(this.adjustments[p.id]);
    if (!value) {
      return;
    }
    const variant = p.variants.find(v => v.id === this.adjustVariant[p.id]);
    if (!variant) {
      return;
    }
    this.api.adjustStock(p.id, variant.size.id, variant.color.id, value).subscribe({
      next: q => {
        const v = q.variants.find(x => x.size === variant.size.name && x.color === variant.color.name);
        this.ok(`Stock of "${p.name}" ${variant.size.name} / ${variant.color.name} is now ${v?.initial_quantity}`
          + ` (available ${v?.available_quantity})`);
        this.adjustments[p.id] = null;
        this.panel.set(null);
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
    const from = this.discountFrom[p.id] || null;
    const to = this.discountTo[p.id] || null;
    // Checked here too, so a bad range fails before the current discount is touched.
    if (from && to && to < from) {
      this.error.set('The To date cannot be before the From date');
      return;
    }
    // Apply replaces the current discount: the active ones end when the new one starts, then the new one is added.
    this.endActiveDiscounts(p, from).pipe(
      switchMap(() => this.api.createDiscount(p.id, {
        percentage: value, description: 'Admin discount', startDate: from, endDate: to
      }))
    ).subscribe({
      next: d => {
        const range = `from ${d.startDate}` + (d.endDate ? ` to ${d.endDate}` : ', no end date');
        this.ok(`${d.percentage}% discount on "${p.name}" ${range}`);
        this.discounts[p.id] = null;
        this.discountFrom[p.id] = '';
        this.discountTo[p.id] = '';
        this.panel.set(null);
        this.load();
      },
      error: err => this.fail(err)
    });
  }

  removeDiscount(p: Product): void {
    this.endActiveDiscounts(p).subscribe({
      next: count => {
        this.panel.set(null);
        this.ok(`Removed the discount from "${p.name}" (${count} switched off)`);
        this.load();
      },
      error: err => this.fail(err)
    });
  }

  /**
   * Ends every discount of the product that is active today, with PUT /api/discounts/{id}.
   * Without a future start date they are switched off now (active=false). With one, they keep running
   * until the day before it, so the old price holds until the new discount starts.
   * The rows stay, so the product page still shows the discount history. Emits how many were changed.
   */
  private endActiveDiscounts(p: Product, newStart: string | null = null): Observable<number> {
    const future = newStart !== null && newStart > this.today();
    const lastDay = future ? this.dayBefore(newStart) : null;
    return this.api.productDiscounts(p.id).pipe(
      switchMap(discounts => {
        const active = discounts.filter(d => d.currentlyActive && (!future || d.endDate === null || d.endDate > lastDay!));
        if (active.length === 0) {
          return of(0);
        }
        return forkJoin(active.map(d => this.api.updateDiscount(d.id, {
          percentage: d.percentage, description: d.description, startDate: d.startDate,
          endDate: future ? lastDay : d.endDate, active: future
        }))).pipe(map(updated => updated.length));
      })
    );
  }

  /** Today as YYYY-MM-DD in local time, the format of the date inputs and the API. */
  private today(): string {
    return this.isoDate(new Date());
  }

  private dayBefore(date: string): string {
    const d = new Date(date + 'T00:00:00');
    d.setDate(d.getDate() - 1);
    return this.isoDate(d);
  }

  private isoDate(d: Date): string {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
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
      sku: '', name: '', description: '', price: 0, genderId: 1, categoryId: 1, brandId: 1,
      variants: [{ sizeId: 1, colorId: 1, initialQuantity: 0 }], imageUrl: null, active: true
    };
  }
}
