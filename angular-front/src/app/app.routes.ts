import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';

import { authGuard } from './security/auth.guard';
import { Forbidden } from './security/forbidden';
import { CreditRequests } from './credit-requests/credit-requests';
import { CreditDashboardPage } from './credit-dashboard/credit-dashboard';
import { Notifications } from './notifications/notifications';

export const routes: Routes = [
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: 'accounts', component: Accounts, canActivate: [authGuard], data: { roles: ['CLIENT', 'ADVISER'] } },
  { path: 'credits', component: CreditRequests, canActivate: [authGuard], data: { roles: ['CLIENT'] } },
  { path: 'notifications', component: Notifications, canActivate: [authGuard], data: { roles: ['CLIENT'] } },
  { path: 'adviser/credit-requests', component: CreditDashboardPage, canActivate: [authGuard], data: { roles: ['ADVISER'] } },
  { path: 'bot', component: BotUi, canActivate: [authGuard], data: { roles: ['ADVISER'] } },
  { path: 'forbidden', component: Forbidden },
  { path: '**', redirectTo: 'accounts' }
];
