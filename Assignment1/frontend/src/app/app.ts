import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './auth.service';
import { CartService } from './cart.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header>
      <a routerLink="/" class="brand">Clothing Store</a>
      <nav>
        <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Shop</a>
        @if (!auth.isStaff()) {
          <a routerLink="/cart" routerLinkActive="active">Cart ({{ cart.count() }})</a>
        }
        @if (auth.isCustomer()) {
          <a routerLink="/orders" routerLinkActive="active">My orders</a>
        }
        @if (auth.isStaff()) {
          <a routerLink="/admin" routerLinkActive="active">Admin</a>
        }
        @if (auth.user(); as user) {
          <span class="muted">{{ user.username }} ({{ user.role }})</span>
          <button class="link" (click)="logout()">Log out</button>
        } @else {
          <a routerLink="/login" routerLinkActive="active">Log in</a>
          <a routerLink="/register" routerLinkActive="active">Register</a>
        }
      </nav>
    </header>
    <main>
      <router-outlet />
    </main>
  `
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly cart = inject(CartService);
  private readonly router = inject(Router);

  logout(): void {
    this.auth.logout();
    this.router.navigate(['/']);
  }
}
