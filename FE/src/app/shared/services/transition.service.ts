import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AudioService } from './audio.service';

@Injectable({ providedIn: 'root' })
export class TransitionService {
  readonly isTransitioning = signal(false);

  private readonly closeDuration = 800;
  private readonly fadeDuration = 500;

  private readonly router = inject(Router);
  private readonly audio = inject(AudioService);

  navigateWithTransition(url: string): void {
    if (this.isTransitioning()) return;

    this.isTransitioning.set(true);
    this.audio.play('transition');

    // 1. Close pokedex animation
    setTimeout(() => {
      // 2. Fade to black
      // 3. Route change
      this.router.navigateByUrl(url).then(() => {
        setTimeout(() => {
          this.isTransitioning.set(false);
        }, this.fadeDuration);
      }).catch(() => {
        this.isTransitioning.set(false);
      });
    }, this.closeDuration);
  }

  returnToMenu(): void {
    if (this.isTransitioning()) return;

    this.isTransitioning.set(true);
    this.audio.play('transition');

    setTimeout(() => {
      this.router.navigateByUrl('/').then(() => {
        setTimeout(() => {
          this.isTransitioning.set(false);
        }, this.fadeDuration);
      }).catch(() => {
        this.isTransitioning.set(false);
      });
    }, this.closeDuration);
  }
}