import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CreditRequest } from '../model/credit-request.model';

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
}
