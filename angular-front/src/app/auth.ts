import Keycloak from 'keycloak-js';
import {HttpInterceptorFn} from '@angular/common/http';
import {CanActivateFn} from '@angular/router';
import {from, switchMap} from 'rxjs';

export const keycloak = new Keycloak({url: 'http://localhost:8080', realm: 'ebank', clientId: 'ebank-angular'});
export const GATEWAY = 'http://localhost:9999';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(GATEWAY + '/')) return next(req);
  return from(keycloak.updateToken(30)).pipe(
    switchMap(() => next(req.clone({setHeaders: {Authorization: `Bearer ${keycloak.token}`}}))));
};

export const hasRole = (role: string): CanActivateFn => () => keycloak.hasRealmRole(role);
