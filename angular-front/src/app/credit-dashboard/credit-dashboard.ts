import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, forkJoin } from 'rxjs';
import { CreditDashboard, CreditRequest, CreditRequestStatus } from '../model/credit-request.model';
import { CreditRequestService } from '../credit-requests/credit-request.service';

@Component({
  selector: 'app-credit-dashboard',
  imports: [DatePipe, DecimalPipe, FormsModule],
  templateUrl: './credit-dashboard.html',
  styleUrl: './credit-dashboard.css'
})
export class CreditDashboardPage implements OnInit {
  private readonly creditRequests = inject(CreditRequestService);

  dashboard: CreditDashboard | null = null;
  requests: CreditRequest[] = [];
  reasons: Record<number, string> = {};
  fromDate = '';
  toDate = '';
  loading = true;
  submittingId: number | null = null;
  errorMessage = '';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.errorMessage = '';
    forkJoin({
      requests: this.creditRequests.getRequests(),
      dashboard: this.creditRequests.getDashboard(this.fromDate || undefined, this.toDate || undefined)
    }).pipe(finalize(() => this.loading = false)).subscribe({
      next: result => {
        this.requests = result.requests;
        this.dashboard = result.dashboard;
      },
      error: () => this.errorMessage = 'Could not load credit requests and dashboard data.'
    });
  }

  decide(request: CreditRequest, status: Extract<CreditRequestStatus, 'ACCEPTED' | 'REJECTED'>): void {
    const reason = (this.reasons[request.id] || '').trim();
    if (!reason) {
      this.errorMessage = 'Enter a decision reason before processing the request.';
      return;
    }
    this.submittingId = request.id;
    this.errorMessage = '';
    this.creditRequests.decide(request.id, status, reason).pipe(
      finalize(() => this.submittingId = null)
    ).subscribe({
      next: () => this.load(),
      error: () => this.errorMessage = 'The decision could not be saved. Reload and try again.'
    });
  }
}
