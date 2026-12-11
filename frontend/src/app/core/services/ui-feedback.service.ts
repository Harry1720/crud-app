import { Injectable, signal } from '@angular/core';

export interface FeedbackField {
  name: string;
  label: string;
  value?: string | number;
  type?: 'text' | 'number' | 'textarea';
  required?: boolean;
  min?: number;
  maxLength?: number;
  placeholder?: string;
}

export interface FeedbackDialogRequest {
  title: string;
  message: string;
  confirmLabel: string;
  cancelLabel?: string;
  danger?: boolean;
  fields?: FeedbackField[];
}

export interface FeedbackDialogResult {
  confirmed: boolean;
  values: Record<string, string>;
}

@Injectable({ providedIn: 'root' })
export class UiFeedbackService {
  readonly dialog = signal<FeedbackDialogRequest | null>(null);
  readonly imagePreview = signal<{ src: string; alt: string } | null>(null);
  readonly toastMessage = signal('');
  readonly toastKind = signal<'success' | 'error' | 'info'>('info');
  private resolveDialog?: (result: FeedbackDialogResult | null) => void;
  private toastTimer?: ReturnType<typeof setTimeout>;

  openDialog(request: FeedbackDialogRequest): Promise<FeedbackDialogResult | null> {
    this.finishDialog(null);
    this.dialog.set(request);
    return new Promise(resolve => { this.resolveDialog = resolve; });
  }

  confirm(message: string, title = 'Xác nhận thao tác'): Promise<boolean> {
    return this.openDialog({ title, message, confirmLabel: 'Xác nhận', cancelLabel: 'Quay lại', danger: true })
      .then(result => result?.confirmed ?? false);
  }

  resolve(result: FeedbackDialogResult | null): void { this.finishDialog(result); }

  notify(message: string, kind: 'success' | 'error' | 'info' = 'success'): void {
    this.toastMessage.set(message);
    this.toastKind.set(kind);
    if (this.toastTimer) clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this.toastMessage.set(''), 4000);
  }

  dismissToast(): void { this.toastMessage.set(''); }

  openImage(src: string, alt: string): void { this.imagePreview.set({ src, alt }); }
  closeImage(): void { this.imagePreview.set(null); }

  private finishDialog(result: FeedbackDialogResult | null): void {
    this.dialog.set(null);
    const resolve = this.resolveDialog;
    this.resolveDialog = undefined;
    resolve?.(result);
  }
}
