import { Injectable, computed, inject, signal } from '@angular/core';
import { StorageService } from './storage.service';

export type SoundEffect = 'select' | 'error' | 'transition' | 'click' | 'button' | 'draw' | 'attack' | 'card_play' | 'victory' | 'match_created';

@Injectable({ providedIn: 'root' })
export class AudioService {
  private readonly soundMap: Record<SoundEffect, string> = {
    select: 'assets/sounds/select.m4a',
    error: 'assets/sounds/error.MP3',
    transition: 'assets/sounds/transition.MP3',
    click: 'assets/sounds/juniorsoundays-ui-sound-95-532185.mp3',
    button: 'assets/sounds/buttonCard.mp3',
    draw: 'assets/sounds/buttonDeck.mp3',
    attack: 'assets/sounds/CardSound.mp3',
    card_play: 'assets/sounds/buttonCard.mp3',
    victory: 'assets/sounds/victory.MP3',
    match_created: 'assets/sounds/match-created.MP3',
  };

  private readonly bgmUrl = 'assets/sounds/Pokémon Red & Blue Music_ Opening Theme.mp3';

  private audioContext: AudioContext | null = null;
  private bgm: HTMLAudioElement | null = null;

  isMuted = computed(() => this.storage.audioMuted());

  bgmPlaying = signal(false);

  private readonly storage = inject(StorageService);

  private getContext(): AudioContext {
    if (!this.audioContext) {
      this.audioContext = new AudioContext();
    }
    return this.audioContext;
  }

  async play(type: SoundEffect): Promise<void> {
    if (this.storage.audioMuted()) return;

    const url = this.soundMap[type];
    if (!url) return;

    try {
      const ctx = this.getContext();
      const response = await fetch(url);
      const arrayBuffer = await response.arrayBuffer();
      const audioBuffer = await ctx.decodeAudioData(arrayBuffer);
      const source = ctx.createBufferSource();
      source.buffer = audioBuffer;
      source.connect(ctx.destination);
      source.start(0);
    } catch {
      console.debug(`Audio file not found: ${url}`);
    }
  }

  async playSound(fileName: string, volume: number = 1.0): Promise<void> {
    console.log('playSound llamado con:', fileName, 'muted?', this.storage.audioMuted());

    if (this.storage.audioMuted()) {
      console.log('Audio muted, cancelando');
      return;
    }

    const url = `assets/sounds/${fileName}`;
    console.log('Intentando cargar:', url);

    try {
      const ctx = this.getContext();
      console.log('Context state antes de resume:', ctx.state);
      if (ctx.state === 'suspended') {
        await ctx.resume();
        console.log('Context resumed, nuevo estado:', ctx.state);
      }

      const response = await fetch(url);
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const arrayBuffer = await response.arrayBuffer();
      const audioBuffer = await ctx.decodeAudioData(arrayBuffer);
      const source = ctx.createBufferSource();
      source.buffer = audioBuffer;
      const gainNode = ctx.createGain();
      gainNode.gain.value = Math.min(1, Math.max(0, volume));
      source.connect(gainNode);
      gainNode.connect(ctx.destination);
      source.start(0);
      console.log('Sonido reproducido correctamente');
    } catch (error) {
      console.error('Error detallado:', error);
    }
  }
  playBGM(): void {
    if (!this.bgm) {
      this.bgm = new Audio(this.bgmUrl);
      this.bgm.loop = true;
      this.bgm.volume = this.storage.soundVolume() / 100;
    }
    this.bgm.play();
    this.bgmPlaying.set(true);
  }

  pauseBGM(): void {
    this.bgm?.pause();
    this.bgmPlaying.set(false);
  }

  toggleBGM(): void {
    if (this.bgmPlaying()) {
      this.pauseBGM();
    } else {
      this.playBGM();
    }
  }

  setVolume(level: number): void {
    this.storage.setVolume(level);
    if (this.bgm) {
      this.bgm.volume = level / 100;
    }
  }

  toggleMute(): void {
    const newMuted = !this.storage.audioMuted();
    this.storage.setAudioMuted(newMuted);
    if (newMuted) {
      this.pauseBGM();
    }
  }
  private loopingSource: AudioBufferSourceNode | null = null;
  private loopingGain: GainNode | null = null;

  async playPokeCenterSound(fileName: string, volume: number = 0.2): Promise<void>{
    if (this.storage.audioMuted()) return;

    // Detener cualquier loop anterior
    this.stopPokeCenterSound();

    const url = `/assets/sounds/${fileName}`;
    try {
      const ctx = this.getContext();
      if (ctx.state === 'suspended') {
        await ctx.resume();
      }

      const response = await fetch(url);
      const arrayBuffer = await response.arrayBuffer();
      const audioBuffer = await ctx.decodeAudioData(arrayBuffer);

      this.loopingSource = ctx.createBufferSource();
      this.loopingSource.buffer = audioBuffer;
      this.loopingSource.loop = true;   // ← bucle infinito

      this.loopingGain = ctx.createGain();
      this.loopingGain.gain.value = Math.min(1, Math.max(0, volume));

      this.loopingSource.connect(this.loopingGain);
      this.loopingGain.connect(ctx.destination);
      this.loopingSource.start(0);
    } catch (error) {
      console.debug(`Error en loop de "${fileName}":`, error);
    }
  }

  stopPokeCenterSound(): void {
    if (this.loopingSource) {
      try { this.loopingSource.stop(); } catch { /* already stopped */ }
      this.loopingSource = null;
    }
    if (this.loopingGain) {
      this.loopingGain.disconnect();
      this.loopingGain = null;
    }
  }
}
