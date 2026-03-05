import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatChipsModule } from '@angular/material/chips';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { OrderService, Order, OrderFlow } from '../../services/order.service';
import { interval, switchMap, takeWhile } from 'rxjs';
import { MatListModule } from '@angular/material/list';

@Component({
  selector: 'app-order-status',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatChipsModule,
    MatProgressSpinnerModule,
    MatListModule
  ],
  templateUrl: './order-status.component.html',
  styleUrl: './order-status.component.scss'
})
export class OrderStatusComponent implements OnInit {
  order: Order | null = null;
  flow: OrderFlow | null = null;
  loading = true;
  polling = true;
  actionInProgress = false;
  actionError: string | null = null;

  constructor(
    private route: ActivatedRoute,
    private orderService: OrderService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) return;
    const orderId = +id;
    this.orderService.getOrder(orderId).subscribe({
      next: (o) => {
        this.order = o;
        this.loading = false;
        this.refreshFlow(orderId);
        if (o.status === 'PENDING') {
          this.startPolling(orderId);
        }
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  private refreshFlow(orderId: number): void {
    this.orderService.getOrderFlow(orderId).subscribe({
      next: (f) => this.flow = f
    });
  }

  private startPolling(orderId: number): void {
    interval(2000).pipe(
      switchMap(() => this.orderService.getOrder(orderId)),
      takeWhile((o) => o.status === 'PENDING', true)
    ).subscribe((o) => {
      this.order = o;
      this.refreshFlow(orderId);
      if (o.status !== 'PENDING') {
        this.polling = false;
      }
    });
  }

  approve(): void {
    if (!this.order || this.actionInProgress) return;
    this.actionInProgress = true;
    this.actionError = null;
    this.orderService.approveOrder(this.order.id).subscribe({
      next: (o) => {
        this.order = o;
        this.refreshFlow(o.id);
        this.actionInProgress = false;
      },
      error: (err) => {
        this.actionError = err?.error?.message || err?.message || 'Failed to approve';
        this.actionInProgress = false;
      }
    });
  }

  reject(): void {
    if (!this.order || this.actionInProgress) return;
    this.actionInProgress = true;
    this.actionError = null;
    this.orderService.rejectOrder(this.order.id).subscribe({
      next: (o) => {
        this.order = o;
        this.refreshFlow(o.id);
        this.actionInProgress = false;
      },
      error: (err) => {
        this.actionError = err?.error?.message || err?.message || 'Failed to reject';
        this.actionInProgress = false;
      }
    });
  }

  getStatusColor(status: string): 'primary' | 'accent' | 'warn' | '' {
    switch (status) {
      case 'APPROVED': return 'primary';
      case 'REJECTED': return 'warn';
      case 'PENDING_MANUAL_REVIEW': return 'accent';
      default: return 'accent';
    }
  }
}
