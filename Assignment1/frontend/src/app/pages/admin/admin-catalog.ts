import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../../api.service';
import { AuthService } from '../../auth.service';
import { Lookup, LookupType } from '../../models';

@Component({
  selector: 'app-admin-catalog',
  imports: [FormsModule],
  template: `
    <div class="row">
      <label>Manage
        <select [(ngModel)]="type" (ngModelChange)="load()">
          <option value="categories">Categories</option><option value="brands">Brands</option>
          <option value="sizes">Sizes</option><option value="colors">Colors</option><option value="genders">Genders</option>
        </select>
      </label>
    </div>
    @if (error()) { <p class="error">{{ error() }}</p> }
    <div class="row card" style="margin: 12px 0">
      <input [(ngModel)]="name" placeholder="Name" />
      @if (type === 'categories' || type === 'brands') { <input [(ngModel)]="description" placeholder="Description" /> }
      @if (type === 'colors') { <input [(ngModel)]="hexCode" placeholder="#RRGGBB" style="width: 100px" /> }
      @if (type === 'sizes') { <input type="number" [(ngModel)]="sortOrder" placeholder="Order" style="width: 80px" /> }
      <button (click)="add()">Add</button>
    </div>
    <table>
      <tr><th>Id</th><th>Name</th><th>Slug (used in search)</th><th>Details</th><th></th></tr>
      @for (item of items(); track item.id) {
        <tr>
          <td>{{ item.id }}</td><td>{{ item.name }}</td><td><code>{{ item.slug }}</code></td>
          <td>{{ item.description ?? item.hexCode ?? item.sortOrder ?? '' }}</td>
          <td>@if (auth.canManageOrders()) { <button class="link" (click)="remove(item)">Delete</button> }</td>
        </tr>
      }
    </table>
  `
})
export class AdminCatalog implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly auth = inject(AuthService);

  protected readonly items = signal<Lookup[]>([]);
  protected readonly error = signal('');
  protected type: LookupType = 'categories';
  protected name = '';
  protected description = '';
  protected hexCode = '';
  protected sortOrder: number | null = null;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.error.set('');
    this.api.lookups(this.type).subscribe(v => this.items.set(v));
  }

  add(): void {
    const body: Partial<Lookup> = { name: this.name };
    if (this.description) body.description = this.description;
    if (this.hexCode) body.hexCode = this.hexCode;
    if (this.sortOrder !== null) body.sortOrder = this.sortOrder;
    this.api.createLookup(this.type, body).subscribe({
      next: () => {
        this.name = '';
        this.description = '';
        this.hexCode = '';
        this.sortOrder = null;
        this.load();
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  remove(item: Lookup): void {
    this.api.deleteLookup(this.type, item.id).subscribe({
      next: () => this.load(),
      error: err => this.error.set(errorMessage(err))
    });
  }
}
