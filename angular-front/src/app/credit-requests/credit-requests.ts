import { DatePipe } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { CreditRequest } from '../model/credit-request.model';
import { CreditRequestService } from './credit-request.service';

@Component({
  selector: 'app-credit-requests',
  imports: [DatePipe, FormsModule],
  templateUrl: './credit-requests.html',
  styleUrl: './credit-requests.css'
})
export class CreditRequests implements OnInit {
  private readonly creditRequests = inject(CreditRequestService);

  amount: number | null = null;
  durationMonths: number | null = null;
  reviewing = false;
  loading = true;
  submitting = false;
  requests: CreditRequest[] = [];
  submittedReference = '';
  errorMessage = '';

  ngOnInit(): void {
    this.loadRequests();
  }

  reviewRequest(): void {
    this.errorMessage = '';
    if (this.amount === null || this.amount <= 0 || this.durationMonths === null || this.durationMonths <= 0) {
      this.errorMessage = 'Enter an amount and a duration greater than zero.';
      return;
    }
    this.reviewing = true;
  }

  confirmRequest(): void {
    if (this.amount === null || this.durationMonths === null) return;
    this.submitting = true;
    this.errorMessage = '';
    this.creditRequests.createRequest(this.amount, this.durationMonths).pipe(
      finalize(() => this.submitting = false)
    ).subscribe({
      next: request => {
        this.submittedReference = request.reference;
        this.reviewing = false;
        this.amount = null;
        this.durationMonths = null;
        this.loadRequests();
      },
      error: () => this.errorMessage = 'The request could not be submitted. Please try again.'
    });
  }

  private loadRequests(): void {
    this.loading = true;
    this.creditRequests.getRequests().pipe(finalize(() => this.loading = false)).subscribe({
      next: requests => this.requests = requests,
      error: () => this.errorMessage = 'Could not load your credit requests.'
    });
  }
}
