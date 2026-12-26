import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { CreditNotification } from '../model/notification.model';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly unreadCount = new BehaviorSubject(0);
  readonly unreadCount$ = this.unreadCount.asObservable();

  getNotifications(): Observable<CreditNotification[]> {
    return this.http.get<CreditNotification[]>('http://localhost:9999/notification-service/notifications');
  }

  refreshUnreadCount(): Observable<number> {
    return this.http.get<number>('http://localhost:9999/notification-service/notifications/unread-count')
      .pipe(tap(count => this.unreadCount.next(count)));
  }

  markAllSeen(): Observable<void> {
    return this.http.post<void>('http://localhost:9999/notification-service/notifications/mark-seen', {})
      .pipe(tap(() => this.unreadCount.next(0)));
  }
}
