import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CreditDashboard, CreditRequest, CreditRequestStatus } from '../model/credit-request.model';

@Injectable({ providedIn: 'root' })
export class CreditRequestService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = 'http://localhost:9999/credit-service/credit-requests';

  getRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(this.endpoint);
  }

  createRequest(amount: number, durationMonths: number): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(this.endpoint, { amount, durationMonths });
  }

  isTelegramLinked(): Observable<boolean> {
    return this.http.get<boolean>(`${this.endpoint}/telegram-link`);
  }

  createTelegramLink(): Observable<{ code: string; expiresAt: string }> {
    return this.http.post<{ code: string; expiresAt: string }>(`${this.endpoint}/telegram-link`, {});
  }

  getDashboard(from?: string, to?: string): Observable<CreditDashboard> {
    const params: Record<string, string> = {};
    if (from) params['from'] = from;
    if (to) params['to'] = to;
    return this.http.get<CreditDashboard>(`${this.endpoint}/dashboard`, { params });
  }

  decide(id: number, status: Extract<CreditRequestStatus, 'ACCEPTED' | 'REJECTED'>, reason: string): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.endpoint}/${id}/decision`, { status, reason });
  }
}
