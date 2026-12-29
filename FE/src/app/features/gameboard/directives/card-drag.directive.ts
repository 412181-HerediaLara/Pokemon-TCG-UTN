import { Directive, ElementRef, EventEmitter, HostListener, input, Output, inject } from '@angular/core';
import { DragDropService, CardDragPayload } from '../services/drag-drop.service';

@Directive({
  selector: '[appCardDrag]',
})
export class CardDragDirective {
  private readonly dragDrop = inject(DragDropService);
  private readonly el = inject(ElementRef);

  appCardDrag = input.required<CardDragPayload>();

  @Output() readonly cardTap = new EventEmitter<void>();

  private startX = 0;
  private startY = 0;
  private hasDragged = false;

  constructor() {
    this.dragDrop.onDragEnd(() => {
      this.el.nativeElement.classList.remove('dragging');
    });
  }

  @HostListener('pointerdown', ['$event'])
  onPointerDown(event: PointerEvent): void {
    if (event.button !== 0) return;
    this.startX = event.clientX;
    this.startY = event.clientY;
    this.hasDragged = false;
    this.dragDrop.begin(this.appCardDrag(), event.clientX, event.clientY);
  }

  @HostListener('pointermove', ['$event'])
  onPointerMove(event: PointerEvent): void {
    if (this.hasDragged) return;
    const dx = event.clientX - this.startX;
    const dy = event.clientY - this.startY;
    const dist = Math.sqrt(dx * dx + dy * dy);
    if (dist > 6) {
      this.hasDragged = true;
      this.el.nativeElement.classList.add('dragging');
    }
  }

  @HostListener('pointerup', ['$event'])
  onPointerUp(event: PointerEvent): void {
    if (!this.hasDragged) {
      this.cardTap.emit();
      this.dragDrop.cancel();
      return;
    }
    this.el.nativeElement.classList.remove('dragging');
  }

  @HostListener('pointercancel')
  onPointerCancel(): void {
    this.el.nativeElement.classList.remove('dragging');
    this.dragDrop.cancel();
  }
}
