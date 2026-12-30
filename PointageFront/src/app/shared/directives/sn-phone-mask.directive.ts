import { Directive, ElementRef, HostListener, Optional } from '@angular/core';
import { NgControl } from '@angular/forms';

export const SN_PHONE_PREFIX = '+221 ';
export const SN_PHONE_MAX_DIGITS = 9;
export const SN_PHONE_REGEX_STR = '^\\+221\\s?(7[05678]|33)\\s?\\d{3}\\s?\\d{2}\\s?\\d{2}$';
export const SN_PHONE_REGEX = new RegExp(SN_PHONE_REGEX_STR);

/**
 * Directive de masque & validation stricte pour les numéros de téléphone sénégalais.
 * - Préfixe "+221 " toujours présent et non supprimable.
 * - Bloque tout caractère non numérique dès la saisie.
 * - Formate automatiquement en "+221 XX XXX XX XX".
 * - Bloque la saisie dès que les 9 chiffres locaux sont atteints (ex: +221 77 765 66 77).
 */
@Directive({
  selector: 'input[appSnPhoneMask]',
  standalone: true
})
export class SnPhoneMaskDirective {
  constructor(
    private el: ElementRef<HTMLInputElement>,
    @Optional() private ngControl: NgControl
  ) {}

  @HostListener('focus')
  onFocus(): void {
    const input = this.el.nativeElement;
    if (!input.value || !input.value.startsWith('+221')) {
      this.applyValue(SN_PHONE_PREFIX);
    }
    requestAnimationFrame(() => {
      const len = input.value.length;
      input.setSelectionRange(len, len);
    });
  }

  @HostListener('keydown', ['$event'])
  onKeyDown(event: KeyboardEvent): void {
    const input = this.el.nativeElement;
    const allowedNavKeys = [
      'Backspace', 'Delete', 'ArrowLeft', 'ArrowRight', 'Tab', 'Home', 'End'
    ];
    if (event.ctrlKey || event.metaKey || allowedNavKeys.includes(event.key)) {
      if (
        (event.key === 'Backspace' && (input.selectionStart ?? 0) <= SN_PHONE_PREFIX.length && (input.selectionEnd ?? 0) <= SN_PHONE_PREFIX.length)
      ) {
        event.preventDefault();
      }
      return;
    }

    // Bloque tout ce qui n'est pas un chiffre
    if (!/^\d$/.test(event.key)) {
      event.preventDefault();
      return;
    }

    // Bloque au-delà de 9 chiffres locaux (sauf si du texte est sélectionné pour remplacement)
    const digits = this.extractLocalDigits(input.value);
    const hasSelection = (input.selectionEnd ?? 0) > (input.selectionStart ?? 0);
    if (digits.length >= SN_PHONE_MAX_DIGITS && !hasSelection) {
      event.preventDefault();
    }
  }

  @HostListener('input')
  onInput(): void {
    const formatted = this.format(this.el.nativeElement.value);
    this.applyValue(formatted);
  }

  @HostListener('paste', ['$event'])
  onPaste(event: ClipboardEvent): void {
    event.preventDefault();
    const pasted = event.clipboardData?.getData('text') || '';
    const formatted = this.format(pasted);
    this.applyValue(formatted);
  }

  private extractLocalDigits(raw: string): string {
    let digits = (raw || '').replace(/\D/g, '');
    if (digits.startsWith('221')) {
      digits = digits.slice(3);
    } else if (digits.startsWith('00221')) {
      digits = digits.slice(5);
    }
    return digits.slice(0, SN_PHONE_MAX_DIGITS);
  }

  private format(raw: string): string {
    const d = this.extractLocalDigits(raw);
    if (!d.length) return SN_PHONE_PREFIX;

    const parts: string[] = [];
    if (d.length > 0) parts.push(d.slice(0, 2));
    if (d.length > 2) parts.push(d.slice(2, 5));
    if (d.length > 5) parts.push(d.slice(5, 7));
    if (d.length > 7) parts.push(d.slice(7, 9));
    return SN_PHONE_PREFIX + parts.join(' ');
  }

  private applyValue(value: string): void {
    this.el.nativeElement.value = value;
    if (this.ngControl?.control) {
      this.ngControl.control.setValue(value, { emitEvent: true });
    }
  }
}
