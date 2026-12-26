export interface CreditNotification {
  id: number;
  eventId: string;
  reference: string;
  customerId: number;
  status: 'ACCEPTED' | 'REJECTED';
  decisionReason: string;
  createdAt: string;
  seen: boolean;
}
