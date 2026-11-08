import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../../api.service';
import { AuthService } from '../../auth.service';
import { Role, User } from '../../models';

@Component({
  selector: 'app-admin-users',
  imports: [FormsModule, DatePipe],
  template: `
    @if (error()) { <p class="error">{{ error() }}</p> }
    <div class="card">
      <strong>New user</strong>
      <div class="form" style="margin-top: 8px">
        <label>Username <input [(ngModel)]="form.username" /></label>
        <label>Email <input [(ngModel)]="form.email" /></label>
        <label>Password <input type="password" [(ngModel)]="form.password" /></label>
        <label>Role <select [(ngModel)]="form.role">
          @for (r of roles(); track r.id) { <option [value]="r.name">{{ r.name }}</option> }</select></label>
        <button (click)="create()">Create</button>
      </div>
    </div>
    <h2>Users</h2>
    <table>
      <tr><th>Id</th><th>Username</th><th>Email</th><th>Role</th><th>Enabled</th><th>Created</th><th></th></tr>
      @for (u of users(); track u.id) {
        <tr>
          <td>{{ u.id }}</td><td>{{ u.username }}</td><td>{{ u.email }}</td>
          <td>
            @if (u.role === 'CUSTOMER' || u.id === auth.user()?.id) {
              {{ u.role }}
            } @else {
              <select [ngModel]="u.role" (ngModelChange)="update(u, { role: $event })">
                @for (r of staffRoles(); track r.id) { <option [value]="r.name">{{ r.name }}</option> }
              </select>
            }
          </td>
          <td>
            <input type="checkbox" [checked]="u.enabled" [disabled]="u.id === auth.user()?.id"
                   (change)="update(u, { enabled: !u.enabled })" />
          </td>
          <td>{{ u.createdAt | date: 'shortDate' }}</td>
          <td>@if (u.id !== auth.user()?.id) { <button class="link" (click)="remove(u)">Delete</button> }</td>
        </tr>
      }
    </table>
  `
})
export class AdminUsers implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly auth = inject(AuthService);
  protected readonly users = signal<User[]>([]);
  protected readonly roles = signal<Role[]>([]);
  protected readonly error = signal('');
  protected form = { username: '', email: '', password: '', role: 'SIMPLE_USER' };

  ngOnInit(): void {
    this.api.roles().subscribe(r => this.roles.set(r));
    this.load();
  }

  staffRoles(): Role[] {
    return this.roles().filter(r => r.name !== 'CUSTOMER');
  }

  load(): void {
    this.api.users().subscribe({ next: u => this.users.set(u), error: err => this.error.set(errorMessage(err)) });
  }

  create(): void {
    this.error.set('');
    this.api.createUser(this.form).subscribe({
      next: () => {
        this.form = { username: '', email: '', password: '', role: 'SIMPLE_USER' };
        this.load();
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  update(user: User, change: { role?: string; enabled?: boolean }): void {
    this.error.set('');
    this.api.updateUser(user.id, change).subscribe({
      next: () => this.load(),
      error: err => {
        this.error.set(errorMessage(err));
        this.load();
      }
    });
  }

  remove(user: User): void {
    if (!confirm(`Delete user "${user.username}"?`)) {
      return;
    }
    this.api.deleteUser(user.id).subscribe({
      next: () => this.load(),
      error: err => this.error.set(errorMessage(err))
    });
  }
}
