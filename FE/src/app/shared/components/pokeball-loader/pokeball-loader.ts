import {
  ChangeDetectionStrategy, Component, input, effect, signal, inject,
  DestroyRef, ElementRef, afterNextRender, OnDestroy
} from '@angular/core';
import * as THREE from 'three';

interface Phase {
  startTime: number;
  endTime: number;
}

@Component({
  selector: 'app-pokeball-loader',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: '',
  styles: [`
    :host { display: block; position: relative; width: 100%; height: 100%; min-height: 300px; overflow: hidden; }
    :host(.pokeball-loader--overlay) { position: fixed; inset: 0; z-index: 9999; min-height: auto; background: rgba(10, 10, 26, 0.95); }
    :host(.pokeball-loader--inline) { min-height: 300px; width: 100%; }
    canvas { display: block; width: 100%; height: 100%; }
  `],
  host: {
    '[class.pokeball-loader--overlay]': 'mode() === "overlay"',
    '[class.pokeball-loader--inline]': 'mode() === "inline"',
    '[style.display]': 'visible() ? "" : "none"',
  },
})
export class PokeballLoader implements OnDestroy {
  readonly mode = input<'overlay' | 'inline'>('inline');
  readonly loading = input(true);
  readonly visible = signal(true);

  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly destroyRef = inject(DestroyRef);

  private renderer: THREE.WebGLRenderer | null = null;
  private scene: THREE.Scene | null = null;
  private camera: THREE.PerspectiveCamera | null = null;
  private animationId: number | null = null;
  private resizeObs: ResizeObserver | null = null;

  private readonly phases = {
    bounce: { startTime: 0, endTime: 1.5 } as Phase,
    spin: { startTime: 0, endTime: Infinity } as Phase,
    particles: { startTime: 0, endTime: Infinity } as Phase,
    pulse: { startTime: 0, endTime: 0.3 } as Phase,
  };

  private pokeballGroup: THREE.Group | null = null;
  private buttonGlowMat: THREE.MeshPhongMaterial | null = null;
  private particleSystem: { points: THREE.Points; velocities: Float32Array; positions: Float32Array } | null = null;

  constructor() {
    effect(() => {
      if (this.loading()) {
        this.visible.set(true);
        const timer = setTimeout(() => this.visible.set(false), 15000);
        this.destroyRef.onDestroy(() => clearTimeout(timer));
        if (!this.renderer) this.initThree();
      } else {
        this.visible.set(false);
        this.stopAnimation();
      }
    });

    afterNextRender(() => {
      if (this.loading() && !this.renderer) this.initThree();
    });
  }

  private initThree(): void {
    const el = this.host.nativeElement;

    const renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true });
    renderer.localClippingEnabled = true;
    renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
    el.appendChild(renderer.domElement);
    this.renderer = renderer;

    const scene = new THREE.Scene();
    this.scene = scene;

    const camera = new THREE.PerspectiveCamera(50, el.clientWidth / el.clientHeight, 0.1, 100);
    camera.position.set(0, 0.5, 6);
    camera.lookAt(0, 0, 0);
    this.camera = camera;

    this.resizeObs = new ResizeObserver(() => {
      const w = el.clientWidth;
      const h = el.clientHeight;
      if (w === 0 || h === 0) return;
      renderer.setSize(w, h, true);
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
    });
    this.resizeObs.observe(el);

    this.buildPokeball(scene);
    this.buildParticles(scene);
    this.buildLights(scene);

    this.startAnimation();
  }

  private buildLights(scene: THREE.Scene): void {
    scene.add(new THREE.AmbientLight(0x404060));
    const key = new THREE.DirectionalLight(0xffffff, 1.5);
    key.position.set(3, 4, 5);
    scene.add(key);
    const fill = new THREE.DirectionalLight(0x8888ff, 0.5);
    fill.position.set(-3, 1, -2);
    scene.add(fill);
    const rim = new THREE.PointLight(0xffffff, 0.4);
    rim.position.set(0, -3, 0);
    scene.add(rim);
  }

  private buildPokeball(scene: THREE.Scene): void {
    const group = new THREE.Group();

    const clipTop = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0);
    const clipBottom = new THREE.Plane(new THREE.Vector3(0, -1, 0), 0);
    const radius = 2;

    const geo = new THREE.SphereGeometry(radius, 48, 48);

    const topMat = new THREE.MeshPhongMaterial({
      color: 0xdc0a2d,
      shininess: 60,
      clipShadows: true,
      clippingPlanes: [clipTop],
    });
    const topHalf = new THREE.Mesh(geo, topMat);
    group.add(topHalf);

    const bottomMat = new THREE.MeshPhongMaterial({
      color: 0xf5f5f5,
      shininess: 40,
      clipShadows: true,
      clippingPlanes: [clipBottom],
    });
    const bottomHalf = new THREE.Mesh(geo, bottomMat);
    group.add(bottomHalf);

    const bandMat = new THREE.MeshPhongMaterial({ color: 0x222222, shininess: 20 });
    const band = new THREE.Mesh(
      new THREE.CylinderGeometry(radius + 0.04, radius + 0.04, 0.08, 48),
      bandMat,
    );
    group.add(band);

    const btnOuter = new THREE.Mesh(
      new THREE.TorusGeometry(0.38, 0.03, 12, 24),
      new THREE.MeshStandardMaterial({ color: 0x111111, roughness: 0.3, metalness: 0.2 }),
    );
    btnOuter.position.set(0, 0, radius + 0.01);
    btnOuter.rotation.x = Math.PI / 2;
    group.add(btnOuter);

    const btnDisc = new THREE.Mesh(
      new THREE.CircleGeometry(0.32, 24),
      new THREE.MeshPhongMaterial({ color: 0xffffff, shininess: 80 }),
    );
    btnDisc.position.set(0, 0, radius + 0.03);
    btnDisc.rotation.x = Math.PI / 2;
    group.add(btnDisc);

    const btnGlowMat = new THREE.MeshPhongMaterial({
      color: 0xffffff,
      emissive: 0xff4444,
      emissiveIntensity: 0.4,
    });
    this.buttonGlowMat = btnGlowMat;
    const btnGlow = new THREE.Mesh(
      new THREE.RingGeometry(0.08, 0.2, 24),
      btnGlowMat,
    );
    btnGlow.position.set(0, 0, radius + 0.05);
    btnGlow.rotation.x = Math.PI / 2;
    group.add(btnGlow);

    this.pokeballGroup = group;
    scene.add(group);
  }

  private buildParticles(scene: THREE.Scene): void {
    const count = 150;
    const positions = new Float32Array(count * 3);
    const velocities = new Float32Array(count * 3);

    for (let i = 0; i < count; i++) {
      const r = 2.8 + Math.random() * 2.5;
      const theta = Math.random() * Math.PI * 2;
      const phi = Math.acos(2 * Math.random() - 1);
      positions[i * 3]     = r * Math.sin(phi) * Math.cos(theta);
      positions[i * 3 + 1] = r * Math.cos(phi);
      positions[i * 3 + 2] = r * Math.sin(phi) * Math.sin(theta);

      velocities[i * 3]     = (Math.random() - 0.5) * 0.008;
      velocities[i * 3 + 1] = 0.008 + Math.random() * 0.015;
      velocities[i * 3 + 2] = (Math.random() - 0.5) * 0.008;
    }

    const geo = new THREE.BufferGeometry();
    geo.setAttribute('position', new THREE.BufferAttribute(positions, 3));

    const mat = new THREE.PointsMaterial({
      color: 0xffffff,
      size: 0.04,
      transparent: true,
      opacity: 0.6,
      blending: THREE.AdditiveBlending,
      depthWrite: false,
    });

    const points = new THREE.Points(geo, mat);
    scene.add(points);

    this.particleSystem = {
      points,
      velocities: new Float32Array(velocities),
      positions: new Float32Array(positions),
    };
  }

  private startAnimation(): void {
    const timer = new THREE.Timer();
    const render = (timestamp: number) => {
      if (!this.renderer || !this.scene || !this.camera) return;
      if (!this.visible()) { this.animationId = null; return; }

      timer.update(timestamp);
      const dt = timer.getDelta();
      const time = timer.getElapsed();

      this.updateBounce(time);
      if (this.pokeballGroup) {
        this.pokeballGroup.rotation.y += dt * 0.4;
      }

      this.updateParticles(dt);
      this.updateButtonPulse(time);

      this.renderer.render(this.scene, this.camera);
      this.animationId = requestAnimationFrame(render);
    };
    this.animationId = requestAnimationFrame(render);
  }

  private updateBounce(time: number): void {
    if (!this.pokeballGroup) return;
    const cycle = time % this.phases.bounce.endTime;
    const t = cycle / this.phases.bounce.endTime;
    const bounce = Math.sin(t * Math.PI * 2) * 0.08;
    this.pokeballGroup.position.y = bounce;
  }

  private updateParticles(dt: number): void {
    if (!this.particleSystem) return;
    const { positions, velocities, points } = this.particleSystem;
    const pos = points.geometry.attributes['position'].array as Float32Array;
    const count = pos.length / 3;

    for (let i = 0; i < count; i++) {
      pos[i * 3]     += velocities[i * 3] * dt * 30;
      pos[i * 3 + 1] += velocities[i * 3 + 1] * dt * 30;
      pos[i * 3 + 2] += velocities[i * 3 + 2] * dt * 30;

      const r = Math.sqrt(
        pos[i * 3] * pos[i * 3] +
        pos[i * 3 + 1] * pos[i * 3 + 1] +
        pos[i * 3 + 2] * pos[i * 3 + 2],
      );

      if (r > 6 || pos[i * 3 + 1] > 3) {
        const theta = Math.random() * Math.PI * 2;
        const phi = Math.acos(2 * Math.random() - 1);
        const rr = 2.5 + Math.random() * 1.5;
        pos[i * 3]     = rr * Math.sin(phi) * Math.cos(theta);
        pos[i * 3 + 1] = -2 - Math.random();
        pos[i * 3 + 2] = rr * Math.sin(phi) * Math.sin(theta);
      }
    }
    points.geometry.attributes['position'].needsUpdate = true;
  }

  private updateButtonPulse(time: number): void {
    if (!this.buttonGlowMat) return;
    const cycle = time % this.phases.pulse.endTime;
    const t = cycle / this.phases.pulse.endTime;
    const intensity = 0.3 + Math.sin(t * Math.PI * 2) * 0.25;
    this.buttonGlowMat.emissiveIntensity = Math.max(0, intensity);
  }

  private stopAnimation(): void {
    if (this.animationId !== null) {
      cancelAnimationFrame(this.animationId);
      this.animationId = null;
    }
  }

  ngOnDestroy(): void {
    this.stopAnimation();
    this.resizeObs?.disconnect();
    if (this.renderer) {
      this.renderer.dispose();
      this.renderer.domElement.remove();
    }
    this.scene?.traverse((obj: THREE.Object3D) => {
      if (obj instanceof THREE.Mesh || obj instanceof THREE.Points) {
        obj.geometry.dispose();
        if (Array.isArray(obj.material)) {
          obj.material.forEach((m: THREE.Material) => m.dispose());
        } else {
          obj.material.dispose();
        }
      }
    });
  }
}
