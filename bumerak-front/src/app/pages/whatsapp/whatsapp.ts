import { apiBase } from '../../api-environment';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { firstValueFrom } from 'rxjs';

interface StoreOption {
  id: number;
  name: string;
}

interface Conversation {
  id: number;
  contact: string;
  lastMessageAt: number;
  lastInboundAt: number;
}

interface Inbox {
  phoneNumberId: string | null;
  sendingEnabled: boolean;
  conversations: Conversation[];
}

type CaseKind = 'QUOTE' | 'SUPPORT';

interface CaseFile {
  id: number;
  kind: CaseKind;
  title: string;
  details: string;
  status: string;
  amount: number | null;
}

interface History {
  conversation: Conversation;
  messages: { id: number; direction: 'IN' | 'OUT'; body: string; sentAt: number }[];
  cases: CaseFile[];
}

@Component({
  selector: 'app-whatsapp',
  imports: [DatePipe, FormsModule],
  templateUrl: './whatsapp.html',
  styleUrl: './whatsapp.css',
})
export class WhatsAppComponent {
  private readonly http = inject(HttpClient);
  private readonly route = inject(ActivatedRoute);
  private readonly api = `${apiBase}`;

  readonly stores = signal<StoreOption[]>([]);
  readonly storeId = signal<number | null>(null);
  readonly inbox = signal<Inbox | null>(null);
  readonly history = signal<History | null>(null);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  reply = '';
  draft: CaseFile | null = null;

  readonly statuses = {
    OPEN: 'Abierto', READY: 'Preparado', SENT: 'Enviado', ACCEPTED: 'Aceptado',
    REJECTED: 'Rechazado', IN_PROGRESS: 'En curso', RESOLVED: 'Resuelto',
  };
  readonly caseStatuses: Record<CaseKind, (keyof typeof this.statuses)[]> = {
    QUOTE: ['OPEN', 'READY', 'SENT', 'ACCEPTED', 'REJECTED'],
    SUPPORT: ['OPEN', 'IN_PROGRESS', 'RESOLVED'],
  };

  ngOnInit(): void {
    void this.run(async () => {
      const stores = await firstValueFrom(this.http.get<StoreOption[]>(this.api + '/whatsapp/stores'));
      this.stores.set(stores);
      const requested = Number(this.route.snapshot.queryParamMap.get('store'));
      const selected = stores.find(store => store.id === requested) ?? stores[0];
      if (selected) {
        this.storeId.set(selected.id);
        await this.loadInbox();
      }
    });
  }

  selectStore(id: number): void {
    void this.run(async () => {
      this.storeId.set(id);
      this.inbox.set(null);
      this.history.set(null);
      this.reply = '';
      this.draft = null;
      await this.loadInbox();
    });
  }

  refresh(): void {
    void this.run(async () => {
      await this.loadInbox();
      const current = this.history();
      if (current) await this.loadHistory(current.conversation.id);
    });
  }

  open(id: number): void {
    void this.run(async () => {
      await this.loadHistory(id);
      this.reply = '';
      this.draft = null;
    });
  }

  canReply(history: History): boolean {
    return this.inbox()?.sendingEnabled === true &&
      history.conversation.lastInboundAt * 1000 + 86_400_000 > Date.now();
  }

  send(history: History): void {
    const body = this.reply.trim();
    if (!body || !this.canReply(history)) return;
    void this.run(async () => {
      const id = history.conversation.id;
      await firstValueFrom(this.http.post(this.conversationUrl(id) + '/messages', { body }));
      this.reply = '';
      this.notice.set('Meta aceptó el mensaje.');
      await this.loadHistory(id);
      await this.loadInbox();
    });
  }

  edit(kind: CaseKind, item?: CaseFile): void {
    this.draft = item ? { ...item } : { id: 0, kind, title: '', details: '', status: 'OPEN', amount: null };
  }

  save(history: History, draft: CaseFile): void {
    void this.run(async () => {
      const id = history.conversation.id;
      const url = this.conversationUrl(id) + '/cases';
      const body = { title: draft.title.trim(), details: draft.details.trim() };
      if (draft.id) {
        await firstValueFrom(this.http.put(url + '/' + draft.id, {
          ...body, status: draft.status, amount: draft.amount,
        }));
      } else {
        await firstValueFrom(this.http.post(url, { ...body, kind: draft.kind }));
      }
      this.draft = null;
      await this.loadHistory(id);
    });
  }

  quoteToReply(item: CaseFile): void {
    this.reply = item.title + '\n' + item.details +
      (item.amount === null ? '' : '\nImporte: ' + item.amount.toLocaleString('es-ES', { minimumFractionDigits: 2 }));
  }

  label(status: string): string {
    return this.statuses[status as keyof typeof this.statuses] ?? status;
  }

  private inboxUrl(): string {
    return this.api + '/stores/' + this.storeId() + '/whatsapp/inbox';
  }

  private conversationUrl(id: number): string {
    return this.inboxUrl() + '/' + id;
  }

  private async loadInbox(): Promise<void> {
    this.inbox.set(await firstValueFrom(this.http.get<Inbox>(this.inboxUrl())));
  }

  private async loadHistory(id: number): Promise<void> {
    this.history.set(await firstValueFrom(this.http.get<History>(this.conversationUrl(id))));
  }

  private async run(action: () => Promise<void>): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.notice.set('');
    try {
      await action();
    } catch (error) {
      this.error.set(error instanceof HttpErrorResponse && typeof error.error?.message === 'string'
        ? error.error.message : 'No se pudo completar la operación.');
    } finally {
      this.busy.set(false);
    }
  }
}
