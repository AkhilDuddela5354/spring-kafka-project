import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', redirectTo: '/orders', pathMatch: 'full' },
  { path: 'orders', loadComponent: () => import('./orders/order-list/order-list.component').then(m => m.OrderListComponent) },
  { path: 'orders/create', loadComponent: () => import('./orders/create-order/create-order.component').then(m => m.CreateOrderComponent) },
  { path: 'orders/:id', loadComponent: () => import('./orders/order-status/order-status.component').then(m => m.OrderStatusComponent) },
  { path: '**', redirectTo: '/orders' }
];
