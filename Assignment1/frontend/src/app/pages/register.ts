import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService, errorMessage } from '../api.service';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-register',
  imports: [FormsModule],
  template: `
    <div class="card" style="max-width: 640px">
      <h1>Create a customer account</h1>
      <div class="form">
        <label>Username <input [(ngModel)]="form.username" /></label>
        <label>Email <input type="email" [(ngModel)]="form.email" /></label>
        <label>Password <input type="password" [(ngModel)]="form.password" /></label>
        <label>First name <input [(ngModel)]="form.firstName" /></label>
        <label>Last name <input [(ngModel)]="form.lastName" /></label>
        <label>Phone <input [(ngModel)]="form.phone" /></label>
        <label>Address <input [(ngModel)]="form.address" /></label>
        <label>City <input [(ngModel)]="form.city" /></label>
        <label>Postal code <input [(ngModel)]="form.postalCode" /></label>
        <label>Country <input [(ngModel)]="form.country" /></label>
      </div>
      <p><button (click)="submit()">Register</button></p>
      @if (error()) { <p class="error">{{ error() }}</p> }
    </div>
  `
})
export class RegisterPage {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly error = signal('');
  protected form = {
    username: '', email: '', password: '', firstName: '', lastName: '',
    phone: '', address: '', city: '', postalCode: '', country: ''
  };

  submit(): void {
    this.error.set('');
    this.api.register(this.form).subscribe({
      next: response => {
        this.auth.handleLogin(response);
        this.router.navigate(['/']);
      },
      error: err => this.error.set(errorMessage(err))
    });
  }
}
