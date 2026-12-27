import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { StoreService, StoreSettings } from '../../services/store-service';

@Component({
  selector: 'app-store-settings',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './store-settings.html',
})
export class StoreSettingsComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly stores = inject(StoreService);
  private readonly fb = inject(FormBuilder).nonNullable;
  private readonly storeId = Number(this.route.snapshot.paramMap.get('id'));

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly storeName = signal<string | null>(null);
  readonly error = signal('');
  readonly saved = signal(false);
  readonly savedContactEmail = signal('');
  readonly gmailConnected = signal(false);
  readonly gmailBusy = signal(false);
  readonly gmailError = signal('');
  readonly gmailMessage = signal('');
  readonly gmailPassword = this.fb.control('', [Validators.required, Validators.maxLength(32)]);
  readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(255)]],
    description: ['', Validators.maxLength(1000)],
    imageUrl: ['', Validators.maxLength(500)],
    whatsappNumber: ['', Validators.pattern(/^\+?[1-9][0-9]{7,14}$/)],
    contactEmail: ['', [Validators.email, Validators.maxLength(254)]],
    bankName: ['', Validators.maxLength(100)],
    accountHolder: ['', Validators.maxLength(150)],
    accountNumber: ['', Validators.pattern(/^[0-9]{6,24}$/)],
    showBankToBuyer: false,
    showYapeToBuyer: false,
    yapeNumber: ['', Validators.pattern(/^(?:\+51)?9[0-9]{8}$/)],
  });

  async ngOnInit(): Promise<void> {
    try {
      this.load(await firstValueFrom(this.stores.getSettings(this.storeId)));
      await this.refreshGmail();
    } catch (error) {
      this.error.set(this.message(error, 'No se pudo cargar la configuración de la tienda.'));
    } finally {
      this.loading.set(false);
    }
  }

  async save(): Promise<void> {
    if (this.saving() || this.gmailBusy() || this.form.invalid || !this.storeName()) return;
    this.saved.set(false);
    this.error.set('');
    const { name, description, imageUrl, whatsappNumber, contactEmail, bankName, accountHolder, accountNumber, yapeNumber, showBankToBuyer, showYapeToBuyer } =
      this.form.getRawValue();
    const bank = [bankName.trim(), accountHolder.trim(), accountNumber];
    if (bank.some(Boolean) && !bank.every(Boolean)) {
      this.error.set('Completa el banco, el titular y el número para guardar la cuenta bancaria.');
      return;
    }
    this.saving.set(true);
    this.form.disable();
    try {
      const response = await firstValueFrom(this.stores.updateSettings(this.storeId, {
        store: { name: name.trim(), description: description.trim(), imageUrl: imageUrl.trim(), whatsappNumber, contactEmail },
        bankName: bank[0],
        accountHolder: bank[1],
        accountNumber,
        yapeNumber,
        showBankToBuyer, showYapeToBuyer,
      }));
      this.load(response);
      await this.refreshGmail();
      this.saved.set(true);
    } catch (error) {
      this.error.set(this.message(error, 'No se pudo guardar la configuración.'));
    } finally {
      this.form.enable();
      this.saving.set(false);
    }
  }

  private load(settings: StoreSettings): void {
    this.storeName.set(settings.store.name);
    this.savedContactEmail.set(settings.contactEmail ?? '');
    this.form.reset({
      name: settings.store.name,
      description: settings.store.description ?? '',
      imageUrl: settings.store.imageUrl ?? '',
      whatsappNumber: settings.store.whatsappNumber ?? '',
      contactEmail: settings.contactEmail ?? '',
      bankName: settings.bankName ?? '',
      accountHolder: settings.accountHolder ?? '',
      accountNumber: settings.accountNumber ?? '',
      showBankToBuyer: settings.showBankToBuyer ?? false,
      showYapeToBuyer: settings.showYapeToBuyer ?? false,
      yapeNumber: settings.yapeNumber ?? '',
    });
  }

  async connectGmail(): Promise<void> {
    if (this.gmailBusy() || this.saving() || this.gmailPassword.invalid || !this.savedContactEmail()
        || this.form.controls.contactEmail.value !== this.savedContactEmail()) return;
    const password = this.gmailPassword.value;
    this.gmailPassword.reset();
    this.gmailBusy.set(true);
    this.gmailError.set('');
    this.gmailMessage.set('');
    try {
      const result = await firstValueFrom(this.stores.connectGmail(this.storeId, password));
      this.gmailConnected.set(result.connected);
      this.gmailMessage.set('Gmail aceptó el correo de prueba. Revisa la bandeja de entrada de la tienda.');
    } catch (error) {
      this.gmailError.set(this.message(error, 'No se pudo conectar Gmail.'));
    } finally {
      this.gmailBusy.set(false);
    }
  }

  async disconnectGmail(): Promise<void> {
    if (this.gmailBusy() || this.saving()) return;
    this.gmailBusy.set(true);
    this.gmailError.set('');
    this.gmailMessage.set('');
    try {
      await firstValueFrom(this.stores.disconnectGmail(this.storeId));
      this.gmailConnected.set(false);
      this.gmailMessage.set('Gmail desconectado.');
    } catch (error) {
      this.gmailError.set(this.message(error, 'No se pudo desconectar Gmail.'));
    } finally {
      this.gmailBusy.set(false);
    }
  }

  private async refreshGmail(): Promise<void> {
    this.gmailError.set('');
    this.gmailMessage.set('');
    this.gmailConnected.set(false);
    if (!this.savedContactEmail()) return;
    try {
      const result = await firstValueFrom(this.stores.getGmailConnection(this.storeId));
      this.gmailConnected.set(result.connected);
    } catch (error) {
      this.gmailError.set(this.message(error, 'No se pudo consultar la conexión de Gmail.'));
    }
  }

  private message(error: unknown, fallback: string): string {
    return error instanceof HttpErrorResponse && typeof error.error?.message === 'string'
      ? error.error.message : fallback;
  }
}
