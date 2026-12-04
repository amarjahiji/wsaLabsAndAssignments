import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../api.service';
import { AuthService } from '../auth.service';
import { CartService } from '../cart.service';
import { Lookup, LookupRef, Page, Product } from '../models';

@Component({
  selector: 'app-products',
  imports: [FormsModule, RouterLink, CurrencyPipe],
  template: `
    <div class="layout">
      <aside class="card stack">
        <strong>Filters</strong>
        <label>Search <input [(ngModel)]="filters.q" (keyup.enter)="search(0)" placeholder="name, sku..." /></label>
        <label>Gender
          <select [(ngModel)]="filters.gender"><option value="">All</option>
            @for (g of genders(); track g.id) { <option [value]="g.slug">{{ g.name }}</option> }
          </select>
        </label>
        <label>Category
          <select [(ngModel)]="filters.category"><option value="">All</option>
            @for (c of categories(); track c.id) { <option [value]="c.slug">{{ c.name }}</option> }
          </select>
        </label>
        <label>Brand
          <select [(ngModel)]="filters.brand"><option value="">All</option>
            @for (b of brands(); track b.id) { <option [value]="b.slug">{{ b.name }}</option> }
          </select>
        </label>
        <label>Size
          <select [(ngModel)]="filters.size"><option value="">All</option>
            @for (s of sizes(); track s.id) { <option [value]="s.slug">{{ s.name }}</option> }
          </select>
        </label>
        <label>Color
          <select [(ngModel)]="filters.color"><option value="">All</option>
            @for (c of colors(); track c.id) { <option [value]="c.slug">{{ c.name }}</option> }
          </select>
        </label>
        <div class="row">
          <label>Min € <input type="number" min="0" [(ngModel)]="filters.price_min" style="width: 80px" /></label>
          <label>Max € <input type="number" min="0" [(ngModel)]="filters.price_max" style="width: 80px" /></label>
        </div>
        <label>Availability
          <select [(ngModel)]="filters.availability">
            <option value="">Any</option><option value="in_stock">In stock</option><option value="out_of_stock">Out of stock</option>
          </select>
        </label>
        <label>Sort
          <select [(ngModel)]="sort">
            <option value="id:asc">Default</option><option value="price:asc">Price: low to high</option>
            <option value="price:desc">Price: high to low</option><option value="name:asc">Name</option>
            <option value="created_at:desc">Newest</option>
          </select>
        </label>
        <div class="row">
          <button (click)="search(0)">Apply</button>
          <button class="secondary" (click)="reset()">Reset</button>
        </div>
      </aside>

      <section>
        @if (error()) { <p class="error">{{ error() }}</p> }
        @if (message()) { <p class="success">{{ message() }}</p> }
        @if (page(); as p) {
          <p class="muted">{{ p.totalElements }} products found</p>
          <div class="grid">
            @for (product of p.content; track product.id) {
              <div class="card stack">
                <a [routerLink]="['/products', product.id]"><strong>{{ product.name }}</strong></a>
                <span class="muted">{{ product.brand.name }} · {{ product.category.name }} · {{ product.gender.name }}</span>
                <span class="muted">Sizes {{ names(product.sizes) }} · {{ names(product.colors) }}</span>
                <div>
                  @if (product.discountPercentage > 0) {
                    <span class="strike">{{ product.price | currency: 'EUR' }}</span>
                    <span class="price">{{ product.finalPrice | currency: 'EUR' }}</span>
                    <span class="badge sale">-{{ product.discountPercentage }}%</span>
                  } @else {
                    <span class="price">{{ product.price | currency: 'EUR' }}</span>
                  }
                </div>
                <div class="row">
                  @if (!product.inStock) {
                    <span class="badge no">Out of stock</span>
                  } @else if (auth.isAdmin()) {
                    <span class="badge ok">{{ product.availableQuantity }} in stock</span>
                  } @else if (product.availableQuantity <= 5) {
                    <span class="badge sale">Only {{ product.availableQuantity }} left</span>
                  } @else {
                    <span class="badge ok">In stock</span>
                  }
                </div>
                @if (!auth.isAdmin()) {
                  @if (product.variants.length === 1) {
                    <button [disabled]="!product.inStock" (click)="addToCart(product)">Add to cart</button>
                  } @else {
                    <a class="button" [routerLink]="['/products', product.id]">Choose size and color</a>
                  }
                }
              </div>
            } @empty {
              <p>No products match these filters.</p>
            }
          </div>
          @if (p.totalPages > 1) {
            <div class="row" style="margin-top: 16px">
              <button class="secondary" [disabled]="p.page === 0" (click)="search(p.page - 1)">Previous</button>
              <span>Page {{ p.page + 1 }} of {{ p.totalPages }}</span>
              <button class="secondary" [disabled]="p.page + 1 >= p.totalPages" (click)="search(p.page + 1)">Next</button>
            </div>
          }
        }
      </section>
    </div>
  `
})
export class ProductsPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly cart = inject(CartService);
  protected readonly auth = inject(AuthService);

  protected readonly genders = signal<Lookup[]>([]);
  protected readonly categories = signal<Lookup[]>([]);
  protected readonly brands = signal<Lookup[]>([]);
  protected readonly sizes = signal<Lookup[]>([]);
  protected readonly colors = signal<Lookup[]>([]);
  protected readonly page = signal<Page<Product> | null>(null);
  protected readonly error = signal('');
  protected readonly message = signal('');

  protected filters = this.emptyFilters();
  protected sort = 'id:asc';

  ngOnInit(): void {
    this.api.lookups('genders').subscribe(v => this.genders.set(v));
    this.api.lookups('categories').subscribe(v => this.categories.set(v));
    this.api.lookups('brands').subscribe(v => this.brands.set(v));
    this.api.lookups('sizes').subscribe(v => this.sizes.set(v));
    this.api.lookups('colors').subscribe(v => this.colors.set(v));
    this.search(0);
  }

  search(page: number): void {
    const [sortBy, direction] = this.sort.split(':');
    this.error.set('');
    // Lookup filters use slugs (e.g. tommy_hilfiger), the same values the search API accepts.
    this.api.searchProducts({ ...this.filters, sort_by: sortBy, direction, page, page_size: 12 }).subscribe({
      next: result => this.page.set(result),
      error: err => this.error.set(errorMessage(err))
    });
  }

  reset(): void {
    this.filters = this.emptyFilters();
    this.sort = 'id:asc';
    this.search(0);
  }

  names(values: LookupRef[]): string {
    return values.map(v => v.name).join(', ');
  }

  addToCart(product: Product): void {
    this.cart.add(product, product.variants[0]);
    this.message.set(`Added "${product.name}" to the cart`);
  }

  private emptyFilters() {
    return {
      q: '', gender: '', category: '', brand: '', size: '', color: '',
      price_min: null as number | null, price_max: null as number | null, availability: ''
    };
  }
}
