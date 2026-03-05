import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface CreateOrderRequest {
  productId: number;
  quantity: number;
  amount: number;
}

export interface Order {
  id: number;
  productId: number;
  quantity: number;
  amount: number;
  status: string;
  createdAt: string;
}

export interface OrderFlow {
  orderId: number;
  status: string;
  inventoryResult: string;
  fraudResult: string;
  steps: string[];
}

@Injectable({
  providedIn: 'root'
})
export class OrderService {
  private apiUrl = environment.apiUrl;

  constructor(private http: HttpClient) {}

  createOrder(request: CreateOrderRequest): Observable<Order> {
    return this.http.post<Order>(`${this.apiUrl}/orders`, request);
  }

  getOrder(id: number): Observable<Order> {
    return this.http.get<Order>(`${this.apiUrl}/orders/${id}`);
  }

  getAllOrders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${this.apiUrl}/orders`);
  }

  getOrderFlow(id: number): Observable<OrderFlow> {
    return this.http.get<OrderFlow>(`${this.apiUrl}/orders/${id}/flow`);
  }

  approveOrder(id: number): Observable<Order> {
    return this.http.put<Order>(`${this.apiUrl}/orders/${id}/approve`, {});
  }

  rejectOrder(id: number): Observable<Order> {
    return this.http.put<Order>(`${this.apiUrl}/orders/${id}/reject`, {});
  }
}
