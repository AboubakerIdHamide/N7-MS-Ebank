import { DatePipe } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { NotificationService } from './notification.service';
import { CreditNotification } from '../model/notification.model';
import { finalize } from 'rxjs';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css'
})
export class Notifications implements OnInit {
  private readonly notificationService = inject(NotificationService);
  notifications: CreditNotification[] = [];
  loading = true;
  errorMessage = '';
  markSeenErrorMessage = '';

  ngOnInit(): void {
    this.notificationService.getNotifications().pipe(finalize(() => this.loading = false)).subscribe({
      next: notifications => {
        this.notifications = notifications;
        this.notificationService.markAllSeen().subscribe({
          error: () => this.markSeenErrorMessage = 'Could not mark these updates as seen.'
        });
      },
      error: () => this.errorMessage = 'Could not load notifications.'
    });
  }
}
