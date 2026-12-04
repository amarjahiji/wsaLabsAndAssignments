import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../api.service';
import { AuthService } from '../auth.service';
import { CartService } from '../cart.service';

@Component({
  selector: 'app-cart',
  imports: [FormsModule, RouterLink, CurrencyPipe],
  template: `
    <h1>Shopping cart</h1>
    @if (cart.items().length === 0) {
      <p>Your cart is empty. <a routerLink="/">Continue shopping</a></p>
    } @else {
      <table>
        <tr><th>Product</th><th>Unit price</th><th>Quantity</th><th>Total</th><th></th></tr>
        @for (item of cart.items(); track item.key) {
          <tr>
            <td><a [routerLink]="['/products', item.productId]">{{ item.name }}</a> <span class="muted">{{ item.size }} / {{ item.color }}</span></td>
            <td>{{ item.unitPrice | currency: 'EUR' }}</td>
            <td>
              <input type="number" min="1" [max]="item.maxQuantity" [ngModel]="item.quantity"
                     (ngModelChange)="cart.setQuantity(item.key, $event)" style="width: 70px" />
            </td>
            <td>{{ item.unitPrice * item.quantity | currency: 'EUR' }}</td>
            <td><button class="link" (click)="cart.remove(item.key)">Remove</button></td>
          </tr>
        }
        <tr><th colspan="3">Total</th><th>{{ cart.total() | currency: 'EUR' }}</th><th></th></tr>
      </table>

      <div class="card stack" style="margin-top: 16px">
        @if (auth.isCustomer()) {
          <label>Shipping address (leave empty to use your profile address)
            <textarea rows="2" [(ngModel)]="address"></textarea>
          </label>
          <div><button [disabled]="placing()" (click)="checkout()">Place order</button></div>
        } @else {
          <p><a routerLink="/login">Log in</a> or <a routerLink="/register">register</a> as a customer to place the order.</p>
        }
        @if (error()) { <p class="error">{{ error() }}</p> }
      </div>
    }
  `
})
export class CartPage {
  protected readonly cart = inject(CartService);
  protected readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  protected readonly error = signal('');
  protected readonly placing = signal(false);
  protected address = '';

  checkout(): void {
    this.placing.set(true);
    this.error.set('');
    const items = this.cart.items().map(i => ({ productId: i.productId, sizeId: i.sizeId, colorId: i.colorId, quantity: i.quantity }));
    this.api.placeOrder(items, this.address).subscribe({
      next: order => {
        this.cart.clear();
        this.router.navigate(['/orders'], { queryParams: { placed: order.id } });
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.placing.set(false);
      }
    });
  }
}
