import { ChangeDetectionStrategy, Component, input, signal, computed } from '@angular/core';

const HOLO_BACKGROUNDS: Record<string, string> = {
  rainbow: 'conic-gradient(from 0deg, #ff0000, #ff8800, #ffff00, #00ff00, #0088ff, #8800ff, #ff0000)',
  secret: 'linear-gradient(135deg, transparent 15%, rgba(255,215,0,0.35) 25%, rgba(192,192,192,0.25) 35%, rgba(255,215,0,0.35) 45%, transparent 55%)',
  vmax: 'linear-gradient(105deg, transparent 25%, rgba(255,215,0,0.4) 35%, rgba(200,0,223,0.4) 45%, rgba(255,107,107,0.25) 55%, transparent 65%)',
  ultra: 'linear-gradient(105deg, transparent 25%, rgba(255,215,0,0.35) 35%, rgba(200,0,223,0.35) 45%, transparent 65%)',
  standard: 'repeating-linear-gradient(90deg, transparent, transparent 2px, rgba(0,200,255,0.2) 2px, rgba(200,0,223,0.2) 3px, transparent 3px, transparent 5px), repeating-linear-gradient(0deg, transparent, transparent 1px, rgba(255,255,255,0.12) 1px, transparent 2px)',
  rare: 'linear-gradient(135deg, transparent 25%, rgba(200,0,223,0.25) 40%, rgba(102,252,241,0.25) 50%, transparent 65%)',
  uncommon: 'radial-gradient(ellipse at 50% 50%, rgba(100,200,255,0.3) 0%, transparent 65%)',
  common: 'radial-gradient(ellipse at 50% 50%, rgba(255,255,255,0.2) 0%, transparent 70%)',
};

const HOLO_BACKGROUNDS_INTERACTING: Record<string, string> = {
  rainbow: 'conic-gradient(from 0deg, #ff0000, #ff8800, #ffff00, #00ff00, #0088ff, #8800ff, #ff0000)',
  secret: 'linear-gradient(135deg, transparent 10%, rgba(255,215,0,0.55) 20%, rgba(192,192,192,0.4) 30%, rgba(255,215,0,0.55) 40%, transparent 55%)',
  vmax: 'linear-gradient(105deg, transparent 20%, rgba(255,215,0,0.6) 30%, rgba(200,0,223,0.6) 45%, rgba(255,107,107,0.4) 55%, transparent 65%)',
  ultra: 'linear-gradient(105deg, transparent 20%, rgba(255,215,0,0.55) 30%, rgba(200,0,223,0.55) 45%, transparent 65%)',
  standard: 'repeating-linear-gradient(90deg, transparent, transparent 2px, rgba(0,200,255,0.35) 2px, rgba(200,0,223,0.35) 3px, transparent 3px, transparent 5px), repeating-linear-gradient(0deg, transparent, transparent 1px, rgba(255,255,255,0.2) 1px, transparent 2px)',
  rare: 'linear-gradient(135deg, transparent 20%, rgba(200,0,223,0.45) 35%, rgba(102,252,241,0.45) 50%, transparent 65%)',
  uncommon: 'radial-gradient(ellipse at 50% 50%, rgba(100,200,255,0.5) 0%, transparent 50%)',
  common: 'radial-gradient(ellipse at 50% 50%, rgba(255,255,255,0.35) 0%, transparent 60%)',
};

function rarityKey(rarity: string): string {
  const r = rarity.toLowerCase();
  if (r.includes('rainbow'))  return 'rainbow';
  if (r.includes('secret'))   return 'secret';
  if (r.includes('vmax'))     return 'vmax';
  if (r.includes('v') || r.includes('gx') || r.includes('ex') || r.includes('ultra'))
                              return 'ultra';
  if (r.includes('holo'))     return 'standard';
  if (r.includes('rare'))     return 'rare';
  if (r.includes('uncommon')) return 'uncommon';
  return 'common';
}

@Component({
  selector: 'app-holo-card',
  imports: [],
  template: `
    <div class="card"
         [class.interacting]="isInteracting()"
         [class.smooth-return]="smoothReturn()"
         [style.--pointer-x]="pointerX() + '%'"
         [style.--pointer-y]="pointerY() + '%'">
      <button class="card__rotator"
              (mousemove)="onMouseMove($event)"
              (mouseleave)="onMouseLeave()"
              (touchmove)="onTouchMove($event)"
              (touchend)="onTouchEnd()"
              [attr.aria-label]="'Card: ' + (card()?.name ?? '')">
        <div class="card__front"
             [style.transform]="'rotateX(' + rotateX() + 'deg) rotateY(' + rotateY() + 'deg)'">
          @if (imgSrc() && !imgError()) {
            <img [src]="imgSrc()" [alt]="card()?.name ?? ''" class="card__img" width="660" height="921" (error)="imgError.set(true)">
          } @else {
            <div class="card__placeholder">
              <span>{{ card()?.name ?? '' }}</span>
            </div>
          }
          <div class="card__holo" [style.background]="holoBackground()"></div>
          <div class="card__shine"></div>
          <div class="card__glare"></div>
        </div>
      </button>
    </div>
  `,
  styles: [`
    .card {
      --radius: 4.55% / 3.5%;
      --pointer-x: 50%;
      --pointer-y: 50%;
      width: 100%;
      max-width: 320px;
      aspect-ratio: 2.5 / 3.5;
      position: relative;
      transform-style: preserve-3d;
    }
    .card__rotator {
      width: 100%;
      height: 100%;
      background: none;
      border: none;
      padding: 0;
      cursor: pointer;
      perspective: 800px;
    }
    .card__front {
      width: 100%;
      height: 100%;
      position: relative;
      border-radius: var(--radius);
      overflow: hidden;
      box-shadow: 0 10px 20px rgba(0,0,0,0.3);
      transition: transform 0.05s linear;
      transform-style: preserve-3d;
    }
    .card.interacting .card__front {
      will-change: transform;
    }
    .card.smooth-return .card__front {
      transition: transform 0.5s cubic-bezier(0.2, 0.9, 0.4, 1.1);
    }
    .card:not(.interacting) .card__front {
      transition: transform 0.4s ease-out;
    }
    .card__img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      display: block;
    }
    .card__placeholder {
      display: flex;
      align-items: center;
      justify-content: center;
      height: 100%;
      background: linear-gradient(135deg, #1a1a2e, #16213e);
      color: white;
    }

    /* ─── Holo overlay ─── */
    .card__holo {
      position: absolute;
      inset: 0;
      pointer-events: none;
      mix-blend-mode: screen;
      transition: opacity 0.25s;
    }

    /* ─── Shine (mouse-driven radial) ─── */
    .card__shine {
      position: absolute;
      inset: 0;
      background: radial-gradient(circle at var(--pointer-x) var(--pointer-y),
      rgba(255,255,255,0.35) 0%, rgba(255,255,255,0.05) 50%, transparent 80%);
      pointer-events: none;
      opacity: 0;
      transition: opacity 0.2s;
    }
    .card.interacting .card__shine {
      mix-blend-mode: overlay;
      opacity: 1;
    }

    /* ─── Glare (mouse-driven warm) ─── */
    .card__glare {
      position: absolute;
      inset: 0;
      background: radial-gradient(circle at var(--pointer-x) var(--pointer-y),
      rgba(255,255,240,0.15) 0%, transparent 80%);
      pointer-events: none;
      opacity: 0;
      transition: opacity 0.2s;
    }
    .card.interacting .card__glare {
      mix-blend-mode: screen;
      opacity: 0.3;
    }

    @media (max-width: 768px) {
      .card__front {
        transform: none !important;
        transition: none !important;
      }
      .card__shine {
        opacity: 0.12;
      }
      .card.interacting .card__shine {
        opacity: 0.35;
        animation: pulse 2s infinite;
      }
      .card__glare {
        opacity: 0.15;
      }
      .card__holo {
        opacity: 0.5 !important;
      }
      .card.interacting .card__holo {
        opacity: 0.7 !important;
      }
    }
    @keyframes pulse {
      0%,100% { opacity: 0.3; }
      50% { opacity: 0.7; }
    }
  `],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HoloCard {
  readonly card = input.required<any>();
  readonly imgSrc = input<string | null>(null);
  readonly maxRotation = input(15);
  readonly rarity = input<string>('');

  readonly holoBackground = computed(() => {
    const key = rarityKey(this.rarity());
    return this.isInteracting() ? HOLO_BACKGROUNDS_INTERACTING[key] : HOLO_BACKGROUNDS[key];
  });

  protected imgError = signal(false);
  protected isInteracting = signal(false);
  protected smoothReturn = signal(false);
  protected pointerX = signal(50);
  protected pointerY = signal(50);
  protected rotateX = signal(0);
  protected rotateY = signal(0);

  private returnTimeout: any;

  onMouseMove(event: MouseEvent) {
    if (this.returnTimeout) clearTimeout(this.returnTimeout);
    this.smoothReturn.set(false);
    this.isInteracting.set(true);

    const rect = (event.currentTarget as HTMLElement).getBoundingClientRect();
    const x = (event.clientX - rect.left) / rect.width;
    const y = (event.clientY - rect.top) / rect.height;
    this.pointerX.set(x * 100);
    this.pointerY.set(y * 100);

    const max = this.maxRotation();
    this.rotateY.set((x * 2 - 1) * max);
    this.rotateX.set((y * 2 - 1) * -max);
  }

  onMouseLeave() {
    this.isInteracting.set(false);
    this.smoothReturn.set(true);
    this.rotateX.set(0);
    this.rotateY.set(0);
    this.pointerX.set(50);
    this.pointerY.set(50);
    this.returnTimeout = setTimeout(() => {
      this.smoothReturn.set(false);
    }, 500);
  }

  onTouchMove(event: TouchEvent) {
    if (!event.touches[0]) return;
    if (this.returnTimeout) clearTimeout(this.returnTimeout);
    this.smoothReturn.set(false);
    this.isInteracting.set(true);
    const rect = (event.currentTarget as HTMLElement).getBoundingClientRect();
    const touch = event.touches[0];
    const x = (touch.clientX - rect.left) / rect.width;
    const y = (touch.clientY - rect.top) / rect.height;
    this.pointerX.set(x * 100);
    this.pointerY.set(y * 100);
    const max = this.maxRotation();
    this.rotateY.set((x * 2 - 1) * max);
    this.rotateX.set((y * 2 - 1) * -max);
  }

  onTouchEnd() {
    this.onMouseLeave();
  }
}
