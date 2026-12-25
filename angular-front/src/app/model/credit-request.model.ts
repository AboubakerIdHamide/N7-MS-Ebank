export type CreditRequestStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

export interface CreditRequest {
  id: number;
  reference: string;
  customerId: number;
  amount: number;
  durationMonths: number;
  channel?: 'ANGULAR' | 'TELEGRAM';
  status: CreditRequestStatus;
  decisionReason?: string;
  submittedAt: string;
  decidedAt?: string;
}

export interface CreditDashboard {
  pending: number;
  accepted: number;
  rejected: number;
  averageDecisionHours: number;
}
