import { CommonModule } from '@angular/common';
import { Component, HostListener, inject, OnDestroy, OnInit } from '@angular/core';
import { FeedbackDialogResult, UiFeedbackService } from '../../services/ui-feedback.service';

@Component({
  selector: 'app-feedback-overlay',
  standalone: true,
  imports: [CommonModule],
  template: `
    @if (feedback.dialog(); as dialog) {
      <div class="dialog-backdrop" (click)="cancel()" (keydown.escape)="cancel()">
        <section class="dialog-card" role="dialog" aria-modal="true" [attr.aria-label]="dialog.title" (click)="$event.stopPropagation()">
          <header><span class="dialog-icon">{{ dialog.danger ? '!' : '?' }}</span><button type="button" class="dialog-close" aria-label="Đóng" (click)="cancel()">×</button></header>
          <h2>{{ dialog.title }}</h2><p class="dialog-message">{{ dialog.message }}</p>
          <form #dialogForm (submit)="submit($event, dialogForm, dialog.fields || [])">
            @for (field of dialog.fields || []; track field.name) {
              <label class="dialog-field">{{ field.label }}
                @if (field.type === 'textarea') {
                  <textarea [name]="field.name" [required]="field.required || false" [attr.maxlength]="field.maxLength || null" [placeholder]="field.placeholder || ''">{{ field.value ?? '' }}</textarea>
                } @else {
                  <input [type]="field.type || 'text'" [name]="field.name" [value]="field.value ?? ''" [required]="field.required || false" [attr.min]="field.min ?? null" [attr.maxlength]="field.maxLength || null" [placeholder]="field.placeholder || ''">
                }
              </label>
            }
            <footer><button class="dialog-cancel" type="button" (click)="cancel()">{{ dialog.cancelLabel || 'Hủy' }}</button><button [class.danger]="dialog.danger" class="dialog-submit" type="submit">{{ dialog.confirmLabel }}</button></footer>
          </form>
        </section>
      </div>
    }
    @if (feedback.toastMessage()) {
      <div class="toast" [class]="'toast toast-' + feedback.toastKind()" role="status" aria-live="polite"><span>{{ feedback.toastMessage() }}</span><button type="button" aria-label="Đóng thông báo" (click)="feedback.dismissToast()">×</button></div>
    }
    @if (feedback.imagePreview(); as preview) {
      <div class="image-backdrop" role="presentation" (click)="feedback.closeImage()">
        <button type="button" class="image-close" aria-label="Đóng ảnh" (click)="feedback.closeImage()">×</button>
        <figure class="image-preview" role="dialog" aria-modal="true" [attr.aria-label]="preview.alt || 'Xem ảnh'" (click)="$event.stopPropagation()">
          <img [src]="preview.src" [alt]="preview.alt" />
          @if (preview.alt) { <figcaption>{{ preview.alt }}</figcaption> }
        </figure>
      </div>
    }
  `,
  styles: [`
    .dialog-backdrop{position:fixed;inset:0;z-index:10000;background:rgba(28,25,42,.48);display:grid;place-items:center;padding:20px}.dialog-card{width:min(100%,460px);background:#fff;color:#292735;border-radius:16px;padding:24px;box-shadow:0 24px 80px #17132b40;animation:dialog-in .16s ease-out}.dialog-card header{display:flex;justify-content:space-between;align-items:center}.dialog-icon{width:38px;height:38px;border-radius:50%;display:grid;place-items:center;background:#f1edff;color:#664fce;font-size:20px;font-weight:800}.dialog-close{border:0;background:transparent;font-size:26px;color:#777583;cursor:pointer}.dialog-card h2{font-size:20px;margin:15px 0 7px}.dialog-message{margin:0 0 18px;color:#666472;line-height:1.55}.dialog-field{display:grid;gap:7px;margin:14px 0;color:#555361;font-size:13px;font-weight:700}.dialog-field input,.dialog-field textarea{box-sizing:border-box;width:100%;padding:11px 12px;border:1px solid #dedce6;border-radius:9px;font:inherit;color:#292735;background:#fff}.dialog-field textarea{min-height:95px;resize:vertical}.dialog-field input:focus,.dialog-field textarea:focus{outline:3px solid #7058e833;border-color:#7058e8}.dialog-card footer{display:flex;justify-content:flex-end;gap:9px;margin-top:22px}.dialog-card footer button{border:0;border-radius:9px;padding:10px 15px;font-weight:700;cursor:pointer}.dialog-cancel{background:#f2f1f5;color:#555361}.dialog-submit{background:#7058e8;color:#fff}.dialog-submit.danger{background:#bd3c42}.toast{position:fixed;z-index:10001;right:22px;bottom:22px;display:flex;align-items:center;gap:18px;max-width:min(480px,calc(100vw - 32px));padding:13px 16px;border-radius:11px;background:#292735;color:#fff;box-shadow:0 12px 35px #17132b30;font-size:14px;animation:dialog-in .16s ease-out}.toast-success{background:#26734e}.toast-error{background:#a83238}.toast-info{background:#4f48a1}.toast button{border:0;background:transparent;color:inherit;font-size:20px;cursor:pointer}.image-backdrop{position:fixed;inset:0;z-index:10002;display:grid;place-items:center;padding:56px 24px 30px;background:rgba(12,11,18,.9);cursor:zoom-out}.image-close{position:absolute;top:16px;right:22px;width:44px;height:44px;border:1px solid #ffffff55;border-radius:50%;background:#ffffff18;color:#fff;font-size:30px;line-height:1;cursor:pointer}.image-preview{display:grid;justify-items:center;gap:12px;max-width:100%;max-height:100%;margin:0;cursor:default}.image-preview img{display:block;max-width:min(92vw,1500px);max-height:calc(88vh - 35px);object-fit:contain;border-radius:8px;box-shadow:0 18px 70px #0008;cursor:default}.image-preview figcaption{max-width:90vw;color:#fff;text-align:center;font-size:14px}@keyframes dialog-in{from{opacity:0;transform:translateY(6px) scale(.99)}to{opacity:1;transform:none}}@media(prefers-reduced-motion:reduce){.dialog-card,.toast{animation:none}}
  `],
})
export class FeedbackOverlay implements OnInit, OnDestroy {
  readonly feedback = inject(UiFeedbackService);
  private readonly imageClickCapture = (event: MouseEvent): void => {
    if (this.feedback.dialog()) return;
    const target = event.target;
    if (!(target instanceof HTMLImageElement) || !target.currentSrc) return;
    event.preventDefault();
    event.stopImmediatePropagation();
    this.feedback.openImage(target.currentSrc, target.alt);
  };

  ngOnInit(): void { document.addEventListener('click', this.imageClickCapture, true); }
  ngOnDestroy(): void { document.removeEventListener('click', this.imageClickCapture, true); }

  cancel(): void { this.feedback.resolve(null); }

  submit(event: Event, form: HTMLFormElement, fields: { name: string }[]): void {
    event.preventDefault();
    const values = new FormData(form);
    const result: FeedbackDialogResult = { confirmed: true, values: Object.fromEntries(fields.map(field => [field.name, String(values.get(field.name) ?? '')])) };
    this.feedback.resolve(result);
  }

  @HostListener('document:keydown.escape')
  closeOnEscape(): void {
    if (this.feedback.imagePreview()) this.feedback.closeImage();
    else if (this.feedback.dialog()) this.cancel();
  }
}
