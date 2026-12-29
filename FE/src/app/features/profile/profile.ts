import { LowerCasePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';

import { ProfileData } from '../../shared/models/menu.models';
import { UserService } from '../../shared/services/user.service';
import { PokeballLoader } from '../../shared/components/pokeball-loader/pokeball-loader';
import { TranslatePipe } from '@ngx-translate/core';

interface EditForm {
  username: string;
  email: string;
  password: string;
  imgUrl: string;
}

@Component({
  selector: 'app-profile',
  imports: [PokeballLoader, TranslatePipe, LowerCasePipe],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Profile {
  private readonly userService = inject(UserService);

  readonly profile = signal<ProfileData | null>(null);
  readonly loading = signal(true);
  readonly editing = signal(false);
  readonly saving = signal(false);
  readonly editForm = signal<EditForm>({ username: '', email: '', password: '', imgUrl: '' });

  readonly profilePics = ['Fabio.jpg', 'Hernan.jpg', 'Joaco.jpg', 'Ramiro.jpg', 'Santoro.jpg'];

  constructor() {
    const safetyTimer = setTimeout(() => this.loading.set(false), 15000);
    this.userService.getProfile().subscribe({
      next: (p) => {
        clearTimeout(safetyTimer);
        this.profile.set(p);
        this.loading.set(false);
      },
      error: () => {
        clearTimeout(safetyTimer);
        this.loading.set(false);
      },
    });
  }

  startEdit(): void {
    const p = this.profile();
    if (!p) return;
    this.editForm.set({
      username: p.username,
      email: '',
      password: '',
      imgUrl: p.avatarUrl || '',
    });
    this.editing.set(true);
  }

  cancelEdit(): void {
    this.editing.set(false);
  }

  selectProfilePic(pic: string): void {
    this.editForm.update(f => ({ ...f, imgUrl: pic }));
  }

  saveProfile(): void {
    const form = this.editForm();
    const payload: { username: string; email: string; imgUrl: string; password?: string } = { username: form.username, email: form.email, imgUrl: form.imgUrl };
    if (form.password) { payload.password = form.password; }
    this.saving.set(true);
    this.userService.updateProfile(payload).subscribe({
      next: (updated) => {
        this.profile.set(updated);
        this.editing.set(false);
        this.saving.set(false);
      },
      error: () => {
        this.saving.set(false);
      },
    });
  }
}
