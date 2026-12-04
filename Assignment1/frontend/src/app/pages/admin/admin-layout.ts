import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-admin-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <h1>Administration</h1>
    <nav class="tabs">
      <a routerLink="products" routerLinkActive="active">Products</a>
      <a routerLink="catalog" routerLinkActive="active">Catalog</a>
      <a routerLink="orders" routerLinkActive="active">Orders</a>
      <a routerLink="reports" routerLinkActive="active">Reports</a>
      <a routerLink="users" routerLinkActive="active">Users</a>
    </nav>
    <router-outlet />
  `
})
export class AdminLayout {}
