import { Component, DestroyRef, inject, OnInit } from '@angular/core';
import { AuthService } from './security/auth.service';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { UpperCasePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, EMPTY, interval, startWith, switchMap } from 'rxjs';
import { NotificationService } from './notifications/notification.service';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, UpperCasePipe],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App implements OnInit {
  readonly auth = inject(AuthService);
  unreadNotificationCount = 0;
  private readonly destroyRef = inject(DestroyRef);
  private readonly notifications = inject(NotificationService);

  ngOnInit(): void {
    this.notifications.unreadCount$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(count => this.unreadNotificationCount = count);

    if (!this.auth.hasRole('CLIENT')) return;
    interval(30_000).pipe(
      startWith(0),
      switchMap(() => this.notifications.refreshUnreadCount().pipe(catchError(() => EMPTY))),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe();
  }
}
