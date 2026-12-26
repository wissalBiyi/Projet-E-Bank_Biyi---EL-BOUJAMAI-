import {Component, inject, OnDestroy, signal} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {FormsModule} from '@angular/forms';
import {DatePipe} from '@angular/common';
import {GATEWAY} from '../auth';

@Component({selector: 'app-credit', imports: [FormsModule, DatePipe], templateUrl: './credit.html'})
export class Credit implements OnDestroy {
  private http = inject(HttpClient);
  private api = GATEWAY + '/CREDIT-SERVICE/api';
  amount: number | null = null;
  months: number | null = null;
  private requestId = '';
  confirming = signal(false);
  message = signal('');
  code = signal('');
  requests = signal<any[]>([]);
  notifications = signal<any[]>([]);
  private timer = setInterval(() => this.refresh(), 5000);

  constructor() { this.refresh(); }
  ngOnDestroy() { clearInterval(this.timer); }

  refresh() {
    this.http.get<any[]>(this.api + '/requests/mine').subscribe(r => this.requests.set(r));
    this.http.get<any[]>(GATEWAY + '/NOTIFICATION-SERVICE/notifications').subscribe(n => this.notifications.set(n));
  }

  review() {
    this.requestId = crypto.randomUUID();
    this.confirming.set(true);
  }

  confirm() {
    this.http.post<any>(this.api + '/requests',
      {amount: this.amount, durationMonths: this.months, requestId: this.requestId}).subscribe({
      next: r => {
        this.message.set('Demande enregistrée, référence ' + r.reference);
        this.confirming.set(false);
        this.refresh();
      },
      error: () => this.message.set('Dépôt refusé ou service indisponible. Vérifiez le montant et la durée.')
    });
  }

  linkTelegram() {
    this.http.post<any>(this.api + '/telegram/link-code', {}).subscribe(r => this.code.set(r.code));
  }
}
