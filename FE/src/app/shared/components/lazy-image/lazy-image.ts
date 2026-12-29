// =============================================================================
// shared/lazy-image.ts
// =============================================================================
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  input,
  OnDestroy,
  AfterViewInit,
  signal,
  computed,
  viewChild,
  effect,
} from '@angular/core';

@Component({
  selector: 'app-lazy-image',
  standalone: true,
  templateUrl: './lazy-image.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LazyImageComponent implements AfterViewInit, OnDestroy {
  // ─── Inputs ──────────────────────────────────────────────────────────────
  // Ahora acepta null | undefined y los trata como placeholder
  src = input<string | null | undefined>('');
  lowResSrc = input<string | null | undefined>('');
  placeholder = input<string>('');
  alt = input<string | null | undefined>('');

  // ─── Referencias internas ──────────────────────────────────────────────
  private imgRef = viewChild<ElementRef<HTMLImageElement>>('img');
  private observer: IntersectionObserver | null = null;

  private isLoaded = signal(false);
  private currentSrcSignal = signal<string>('');

  currentSrc = computed(() => this.currentSrcSignal());

  constructor() {
    // Inicializar con el placeholder adecuado
    this.currentSrcSignal.set(this.getInitialSrc());

    // Si src cambia y ya está cargado, no hacemos nada (ya se cargó la alta resolución)
    // Pero si cambia a null, podemos resetear al placeholder
    effect(() => {
      const newSrc = this.src();
      if (!newSrc && this.isLoaded()) {
        // Si se pone a null después de cargado, volvemos al placeholder
        this.isLoaded.set(false);
        this.currentSrcSignal.set(this.getInitialSrc());
      }
    });
  }

  ngAfterViewInit(): void {
    const imgElement = this.imgRef()?.nativeElement;
    if (!imgElement) return;

    this.observer = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting && !this.isLoaded()) {
          this.loadHighRes();
          this.observer?.disconnect();
        }
      },
      { rootMargin: '0px 0px 200px 0px' }
    );
    this.observer.observe(imgElement);
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }

  // ─── Métodos privados ────────────────────────────────────────────────────
  private getInitialSrc(): string {
    // Prioridad: lowResSrc -> placeholder -> default
    const low = this.lowResSrc();
    if (low) return low;
    const ph = this.placeholder();
    if (ph) return ph;
    return this.getDefaultPlaceholder();
  }

  private loadHighRes(): void {
    const highRes = this.src();
    if (!highRes) {
      // Si no hay src, mostramos placeholder
      this.currentSrcSignal.set(this.getInitialSrc());
      return;
    }

    const img = this.imgRef()?.nativeElement;
    if (!img) return;

    img.src = highRes;
    img.onload = () => {
      this.isLoaded.set(true);
      this.currentSrcSignal.set(highRes);
      img.onerror = null;
    };
    img.onerror = () => {
      this.currentSrcSignal.set(this.getInitialSrc());
    };
  }

  // ─── Eventos del template ──────────────────────────────────────────────────
  onLoad(): void {
    this.isLoaded.set(true);
  }

  onError(): void {
    if (!this.isLoaded()) {
      this.currentSrcSignal.set(this.getInitialSrc());
    }
  }

  private getDefaultPlaceholder(): string {
    return 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="100" height="140" viewBox="0 0 100 140"%3E%3Crect width="100" height="140" fill="%23e0e0e0" rx="8" stroke="%23999" stroke-width="2"/%3E%3Ctext x="50" y="70" font-family="sans-serif" font-size="12" text-anchor="middle" fill="%23999"%3ECard%3C/text%3E%3C/svg%3E';
  }
}
