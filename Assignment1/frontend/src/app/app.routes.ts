import { Routes } from '@angular/router';
import { roleGuard } from './role.guard';

// Pages are lazy loaded. The whole admin area is for ADMIN only; My orders is for CUSTOMER only.
export const routes: Routes = [
  { path: '', loadComponent: () => import('./pages/products').then(m => m.ProductsPage) },
  { path: 'products/:id', loadComponent: () => import('./pages/product-detail').then(m => m.ProductDetailPage) },
  { path: 'cart', loadComponent: () => import('./pages/cart').then(m => m.CartPage) },
  { path: 'login', loadComponent: () => import('./pages/login').then(m => m.LoginPage) },
  { path: 'register', loadComponent: () => import('./pages/register').then(m => m.RegisterPage) },
  {
    path: 'orders',
    canActivate: [roleGuard(['CUSTOMER'])],
    loadComponent: () => import('./pages/my-orders').then(m => m.MyOrdersPage)
  },
  {
    path: 'admin',
    canActivate: [roleGuard(['ADMIN'])],
    loadComponent: () => import('./pages/admin/admin-layout').then(m => m.AdminLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'products' },
      { path: 'products', loadComponent: () => import('./pages/admin/admin-products').then(m => m.AdminProducts) },
      { path: 'catalog', loadComponent: () => import('./pages/admin/admin-catalog').then(m => m.AdminCatalog) },
      { path: 'orders', loadComponent: () => import('./pages/admin/admin-orders').then(m => m.AdminOrders) },
      { path: 'reports', loadComponent: () => import('./pages/admin/admin-reports').then(m => m.AdminReports) },
      { path: 'users', loadComponent: () => import('./pages/admin/admin-users').then(m => m.AdminUsers) }
    ]
  },
  { path: '**', redirectTo: '' }
];
