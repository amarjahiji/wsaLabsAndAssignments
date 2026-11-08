import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../api.service';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="card stack" style="max-width: 360px">
      <h1>Log in</h1>
      <label>Username <input [(ngModel)]="username" name="username" /></label>
      <label>Password <input type="password" [(ngModel)]="password" name="password" (keyup.enter)="submit()" /></label>
      <button (click)="submit()">Log in</button>
      @if (error()) { <p class="error">{{ error() }}</p> }
      <p class="muted">No account? <a routerLink="/register">Register as a customer</a></p>
      <p class="muted">Demo: admin/admin123, advanced/advanced123, simple/simple123, john/john123</p>
    </div>
  `
})
export class LoginPage {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly error = signal('');
  protected username = '';
  protected password = '';

  submit(): void {
    this.error.set('');
    this.api.login(this.username, this.password).subscribe({
      next: response => {
        this.auth.handleLogin(response);
        this.router.navigate([this.auth.isStaff() ? '/admin' : '/']);
      },
      error: err => this.error.set(errorMessage(err))
    });
  }
}
