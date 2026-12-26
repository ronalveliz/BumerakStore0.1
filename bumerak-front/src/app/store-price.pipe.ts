import { CurrencyPipe, registerLocaleData } from '@angular/common';
import localeEsPe from '@angular/common/locales/es-PE';
import { inject, LOCALE_ID, Pipe, PipeTransform } from '@angular/core';

registerLocaleData(localeEsPe);

@Pipe({ name: 'storePrice' })
export class StorePricePipe implements PipeTransform {
  private readonly currencyPipe = new CurrencyPipe(inject(LOCALE_ID));

  transform(amount: number, currencyCode: string | null | undefined): string | null {
    if (!currencyCode) return null;
    return this.currencyPipe.transform(
      amount, currencyCode, 'symbol-narrow', undefined, currencyCode === 'PEN' ? 'es-PE' : undefined,
    );
  }
}
