import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';

import { FormsModule } from '@angular/forms';
import { GameMenuService } from '../pokedex/services/game-menu.service';
import { AuthService } from '../../shared/services/auth.service';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-auth',
  imports: [FormsModule, TranslatePipe],
  templateUrl: './auth.html',
  styleUrl: './auth.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Auth {
  private readonly menu = inject(GameMenuService);
  private readonly authService = inject(AuthService);

  readonly startTab = input<'login' | 'register'>('login');

  readonly username = signal('');
  readonly email = signal('');
  readonly password = signal('');
  readonly confirmPassword = signal('');
  readonly message = signal<{ text: string; type: 'success' | 'error' } | null>(null);
  readonly loading = signal(false);
  readonly success = signal(false);

  readonly isSignIn = computed(() => this.startTab() === 'login');

  private readonly PASSWORD_RULES = [
    { label: 'At least 8 characters', test: (p: string) => p.length >= 8 },
    { label: 'At least 1 uppercase letter', test: (p: string) => /[A-Z]/.test(p) },
    { label: 'At least 1 lowercase letter', test: (p: string) => /[a-z]/.test(p) },
    { label: 'At least 1 digit', test: (p: string) => /\d/.test(p) },
    { label: 'At least 1 special character (!@#$%^&*)', test: (p: string) => /[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?`~]/.test(p) },
  ];

  readonly passwordErrors = computed(() =>
    this.PASSWORD_RULES.filter(r => !r.test(this.password())).map(r => r.label),
  );

  submit(): void {
    const u = this.username().trim();
    const e = this.email().trim();
    const p = this.password();
    const cp = this.confirmPassword();

    this.message.set(null);

    if (!u || !p) {
      this.message.set({ text: 'Username and password are required', type: 'error' });
      return;
    }

    if (!this.isSignIn()) {
      if (!e) {
        this.message.set({ text: 'Email is required', type: 'error' });
        return;
      }
      if (p !== cp) {
        this.message.set({ text: 'Passwords do not match', type: 'error' });
        return;
      }
      const errors = this.passwordErrors();
      if (errors.length > 0) {
        this.message.set({ text: 'Password does not meet requirements', type: 'error' });
        return;
      }
    }

    this.loading.set(true);

    const request = this.isSignIn()
      ? this.authService.login(u, p)
      : this.authService.register(u, e, p);

    request.subscribe({
      next: (res) => {
        this.message.set({ text: this.isSignIn() ? 'Login successful!' : 'Account created!', type: 'success' });
        this.success.set(true);
        setTimeout(() => {
          this.menu.logIn(res.user.userId, res.user.username);
          setTimeout(() => this.menu.openSection('profile'), 600);
        }, 1200);
      },
      error: (err) => {
        const msg = err.message || 'An error occurred. Please try again.';
        this.message.set({ text: msg, type: 'error' });
        this.loading.set(false);
      },
    });
  }
}
