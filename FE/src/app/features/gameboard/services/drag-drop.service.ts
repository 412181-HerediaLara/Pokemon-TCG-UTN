import { Injectable, NgZone, inject, signal } from '@angular/core';
import { Subject } from 'rxjs';

export interface CardDragPayload {
  instanceId: string;
  staticCardId: string;
  type: 'basic' | 'evolution' | 'energy' | 'trainer' | 'tool';
}

export interface DropResult {
  zone: string;
  payload: CardDragPayload;
}

@Injectable({ providedIn: 'root' })
export class DragDropService {
  private readonly ngZone = inject(NgZone);

  readonly payload = signal<CardDragPayload | null>(null);
  readonly ghost = signal<{ x: number; y: number } | null>(null);
  readonly settling = signal(false);

  private readonly dropsSubject = new Subject<DropResult>();
  readonly drops$ = this.dropsSubject.asObservable();

  private startX = 0;
  private startY = 0;
  private isDragging = false;
  private readonly THRESHOLD = 6;
  private settleTimeout: ReturnType<typeof setTimeout> | null = null;
  private boundPointerMove: ((e: PointerEvent) => void) | null = null;
  private boundPointerUp: ((e: PointerEvent) => void) | null = null;
  private dragEndCallback: (() => void) | null = null;

  onDragEnd(callback: () => void): void {
    this.dragEndCallback = callback;
  }

  begin(payload: CardDragPayload, startX: number, startY: number): void {
    this.startX = startX;
    this.startY = startY;
    this.isDragging = false;
    this.payload.set(payload);

    this.boundPointerMove = (e: PointerEvent) => this.onPointerMove(e);
    this.boundPointerUp = (e: PointerEvent) => this.onPointerUp(e);

    document.addEventListener('pointermove', this.boundPointerMove);
    document.addEventListener('pointerup', this.boundPointerUp);
    document.addEventListener('pointercancel', this.boundPointerUp);
  }

  private onPointerMove(event: PointerEvent): void {
    const dx = event.clientX - this.startX;
    const dy = event.clientY - this.startY;
    const dist = Math.sqrt(dx * dx + dy * dy);

    if (!this.isDragging && dist > this.THRESHOLD) {
      this.isDragging = true;
    }

    if (this.isDragging) {
      this.ngZone.run(() => {
        this.ghost.set({ x: event.clientX, y: event.clientY });
      });
    }
  }

  private onPointerUp(event: PointerEvent): void {
    this.removeListeners();

    if (!this.isDragging) {
      this.cancel();
      return;
    }

    const dropZone = this.findDropZone(event.clientX, event.clientY);
    const currentPayload = this.payload();

    if (dropZone && currentPayload) {
      this.ngZone.run(() => {
        this.settling.set(true);
      });

      const center = this.getDropCenter(dropZone);
      this.ngZone.run(() => {
        this.ghost.set({ x: center.x, y: center.y });
      });

      if (this.settleTimeout) clearTimeout(this.settleTimeout);
      this.settleTimeout = setTimeout(() => {
        this.ngZone.run(() => {
          this.dropsSubject.next({ zone: dropZone.getAttribute('data-drop')!, payload: currentPayload });
          this.reset();
        });
      }, 360);
    } else {
      this.cancel();
    }
  }

  cancel(): void {
    this.removeListeners();
    this.reset();
  }

  private reset(): void {
    if (this.settleTimeout) {
      clearTimeout(this.settleTimeout);
      this.settleTimeout = null;
    }
    this.payload.set(null);
    this.ghost.set(null);
    this.settling.set(false);
    this.isDragging = false;
    this.dragEndCallback?.();
  }

  private removeListeners(): void {
    if (this.boundPointerMove) {
      document.removeEventListener('pointermove', this.boundPointerMove);
      this.boundPointerMove = null;
    }
    if (this.boundPointerUp) {
      document.removeEventListener('pointerup', this.boundPointerUp);
      document.removeEventListener('pointercancel', this.boundPointerUp);
      this.boundPointerUp = null;
    }
  }

  private findDropZone(x: number, y: number): HTMLElement | null {
    const el = document.elementFromPoint(x, y);
    if (!el) return null;
    return (el as HTMLElement).closest('[data-drop]');
  }

  private getDropCenter(zone: HTMLElement): { x: number; y: number } {
    const rect = zone.getBoundingClientRect();
    return {
      x: rect.left + rect.width / 2,
      y: rect.top + rect.height / 2,
    };
  }
}
