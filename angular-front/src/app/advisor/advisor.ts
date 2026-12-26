import {Component, inject, signal} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {FormsModule} from '@angular/forms';
import {DatePipe, DecimalPipe} from '@angular/common';
import {GATEWAY} from '../auth';

@Component({selector: 'app-advisor', imports: [FormsModule, DatePipe, DecimalPipe], templateUrl: './advisor.html'})
export class Advisor {
  private http = inject(HttpClient);
  private api = GATEWAY + '/CREDIT-SERVICE/api/advisor';
  from = '';
  to = '';
  reasons: Record<string, string> = {};
  stats = signal<any>(null);
  requests = signal<any[]>([]);
  error = signal('');

  constructor() { this.load(); }

  load() {
    const params: Record<string, string> = {};
    if (this.from) params['from'] = this.from;
    if (this.to) params['to'] = this.to;
    this.http.get(this.api + '/stats', {params}).subscribe(s => this.stats.set(s));
    this.http.get<any[]>(this.api + '/requests', {params}).subscribe(r => this.requests.set(r));
  }

  decide(reference: string, accept: boolean) {
    this.http.post(`${this.api}/requests/${reference}/decision`, {accept, reason: this.reasons[reference]}).subscribe({
      next: () => { this.error.set(''); this.load(); },
      error: e => { this.error.set(e.status === 409 ? 'Demande déjà traitée' : 'Décision impossible (motif obligatoire)'); this.load(); }
    });
  }
}
