import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CreditNotification } from '../model/notification.model';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);

  getNotifications(): Observable<CreditNotification[]> {
    return this.http.get<CreditNotification[]>('http://localhost:9999/notification-service/notifications');
  }
}
