import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {Credit} from './credit/credit';
import {Advisor} from './advisor/advisor';
import {hasRole} from './auth';

export const routes: Routes = [
  {path : "credit" , component : Credit, canActivate: [hasRole('CLIENT')]},
  {path : "advisor" , component : Advisor, canActivate: [hasRole('CONSEILLER')]},
  {path : "accounts" , component : Accounts},
  {path : "bot" , component : BotUi}
];
