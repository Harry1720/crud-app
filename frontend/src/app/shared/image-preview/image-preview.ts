import { Component, HostListener, input, signal } from '@angular/core';

@Component({
  selector: 'app-image-preview',
  standalone: true,
  template: `
    <button
      class="preview-trigger"
      [class.cover-image]="variant() === 'cover'"
      [class.gallery-image]="variant() === 'gallery'"
      type="button"
      [attr.aria-label]="'Xem ảnh: ' + alt()"
      (click)="open()"
    >
      <img [src]="src()" [alt]="alt()" />
    </button>

    @if (isOpen()) {
      <div class="lightbox" role="dialog" aria-modal="true" [attr.aria-label]="'Ảnh: ' + alt()" (click)="close()">
        <button class="close-button" type="button" aria-label="Đóng ảnh" (click)="$event.stopPropagation(); close()">×</button>
        <img class="full-image" [src]="src()" [alt]="alt()" (click)="$event.stopPropagation()" />
      </div>
    }
  `,
  host: { '[class.gallery-preview]': "variant() === 'gallery'" },
  styles: [`
    :host{display:block;min-width:0;width:100%;height:100%}
    :host(.gallery-preview){height:120px}
    .preview-trigger{display:block;width:100%;height:100%;padding:0;border:0;border-radius:inherit;overflow:hidden;background:transparent;cursor:zoom-in}
    .preview-trigger img{display:block;width:100%;height:100%;object-fit:cover;transition:transform .2s ease}
    .preview-trigger:hover img{transform:scale(1.025)}
    .gallery-image{height:120px;border-radius:9px}
    .lightbox{position:fixed;inset:0;z-index:2000;display:flex;align-items:center;justify-content:center;padding:56px 24px 24px;background:rgba(12,10,18,.88);cursor:zoom-out}
    .full-image{display:block;max-width:min(100%,1400px);max-height:calc(100vh - 80px);object-fit:contain;border-radius:8px;box-shadow:0 20px 70px rgba(0,0,0,.4);cursor:default}
    .close-button{position:absolute;top:18px;right:22px;width:44px;height:44px;border:1px solid rgba(255,255,255,.45);border-radius:50%;background:rgba(0,0,0,.3);color:#fff;font-size:32px;line-height:1;cursor:pointer}
    .close-button:hover{background:rgba(255,255,255,.18)}
    @media(max-width:600px){.lightbox{padding:56px 12px 12px}.full-image{max-height:calc(100vh - 72px)}.close-button{top:12px;right:12px}}
  `],
})
export class ImagePreview {
  readonly src = input.required<string>();
  readonly alt = input('Ảnh');
  readonly variant = input<'cover' | 'gallery'>('cover');
  readonly isOpen = signal(false);

  open(): void { this.isOpen.set(true); }
  close(): void { this.isOpen.set(false); }

  @HostListener('document:keydown.escape')
  onEscape(): void { this.close(); }
}
