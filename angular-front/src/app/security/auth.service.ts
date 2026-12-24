import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly keycloak = new Keycloak({ url: 'http://localhost:8080', realm: 'ebank', clientId: 'ebank-angular' });

  async init(): Promise<void> {
    await this.keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
  }

  hasRole(role: string): boolean { return this.keycloak.hasRealmRole(role); }
  logout(): void { void this.keycloak.logout({ redirectUri: window.location.origin }); }
}
