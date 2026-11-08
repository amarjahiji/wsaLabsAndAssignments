import { Injectable, computed, signal } from '@angular/core';
import { AuthResponse, User } from './models';

// The JWT and user are kept in localStorage so the session survives a page refresh.
const STORAGE_KEY = 'webstore.auth';

interface StoredAuth {
  token: string;
  expiresAt: number;
  user: User;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly state = signal<StoredAuth | null>(this.load());

  readonly user = computed(() => this.state()?.user ?? null);
  readonly role = computed(() => this.user()?.role ?? null);
  readonly isLoggedIn = computed(() => this.user() !== null);
  readonly isAdmin = computed(() => this.role() === 'ADMIN');
  readonly isCustomer = computed(() => this.role() === 'CUSTOMER');
  readonly isStaff = computed(() => ['ADMIN', 'ADVANCED_USER', 'SIMPLE_USER'].includes(this.role() ?? ''));
  readonly canManageOrders = computed(() => ['ADMIN', 'ADVANCED_USER'].includes(this.role() ?? ''));

  /** Returns the JWT, or null (and logs out) once it has expired. */
  token(): string | null {
    const current = this.state();
    if (!current) {
      return null;
    }
    if (Date.now() > current.expiresAt) {
      this.logout();
      return null;
    }
    return current.token;
  }

  hasRole(roles: string[]): boolean {
    return roles.includes(this.role() ?? '');
  }

  handleLogin(response: AuthResponse): void {
    const stored: StoredAuth = {
      token: response.token,
      expiresAt: Date.now() + response.expiresIn * 1000,
      user: response.user
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(stored));
    this.state.set(stored);
  }

  logout(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.state.set(null);
  }

  private load(): StoredAuth | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      const parsed = raw ? (JSON.parse(raw) as StoredAuth) : null;
      return parsed && parsed.expiresAt > Date.now() ? parsed : null;
    } catch {
      return null;
    }
  }
}
