You are an expert in TypeScript, Angular, and scalable web application development. You write maintainable, performant, and accessible code following Angular and TypeScript best practices.

## TypeScript Best Practices

- Use strict type checking
- Prefer type inference when the type is obvious
- Avoid the `any` type; use `unknown` when type is uncertain

## Angular Best Practices

- Always use standalone components over NgModules
- Must NOT set `standalone: true` inside Angular decorators. It's the default.
- Use signals for state management
- Implement lazy loading for feature routes
- Do NOT use the `@HostBinding` and `@HostListener` decorators. Put host bindings inside the `host` object of the `@Component` or `@Directive` decorator instead
- Use `NgOptimizedImage` for all static images.
  - `NgOptimizedImage` does not work for inline base64 images.
- Use `resource()` or `httpResource()` for async data fetching instead of manual `effect()` + `Promise` patterns.
- Use `injectAsync()` for lazy-loading heavy services on demand.
- Use `@Service` decorator as a cleaner alternative to `@Injectable({ providedIn: 'root' })`.

## Components

- Keep components small and focused on a single responsibility
- Use `input()` and `output()` functions instead of decorators
- Use `computed()` for derived state
- Set `changeDetection: ChangeDetectionStrategy.OnPush` in `@Component` decorator (optional in Angular 22 — OnPush is now the default for components without explicit strategy)
- Prefer inline templates for small components
- Prefer Signal Forms (`@angular/forms/signals`) for new forms; Reactive Forms remain supported
- Do NOT use `ngClass`, use `class` bindings instead
- Do NOT use `ngStyle`, use `style` bindings instead

## State Management

- Use signals for local component state
- Use `computed()` for derived state
- Keep state transformations pure and predictable
- Do NOT use `mutate` on signals, use `update` or `set` instead
- Use `debounced()` for high-frequency signal updates (search inputs, live-filtering)

## Templates

- Keep templates simple and avoid complex logic
- Use native control flow (`@if`, `@for`, `@switch`) instead of `*ngIf`, `*ngFor`, `*ngSwitch`
- Use the async pipe to handle observables

## Services

- Design services around a single responsibility
- Use the `providedIn: 'root'` option for singleton services, or `@Service` decorator for a cleaner shorthand
- Use the `inject()` function instead of constructor injection

## UI / Design Guidelines

### Design Thinking

Before coding a component or page, understand the context and commit to a consistent aesthetic direction:
- **Purpose**: What problem does this interface solve? Who uses it?
- **Tone**: Dark cyberpunk / Pokémon TCG aesthetic (the existing theme).
- **Constraints**: Angular 22, standalone components, OnPush.
- **Differentiation**: The card game board is the centerpiece — make it feel immersive like a real TCG table.

### Visual Style

- Follow the existing dark theme: background `#0B0C10` / `#1a1a2e`, text `#C5C6C7`, accent cyan `#66FCF1`, attack red `#FF6B6B`, end-turn yellow `#F2A900`
- Fonts: `Inter` for body, `Rajdhani` for headings/buttons (set in `index.html`)
- Use CSS variables for consistent theming
- Cards should have subtle glow on hover, smooth transitions (0.2s)
- HP bars: green gradient, white text overlay
- Disabled buttons: opacity 0.3, no cursor
- All interactive elements need hover/focus/active states
- Status conditions on Pokémon: card rotation (Asleep=90°, Confused=180°, Paralyzed=270°) or icon overlays (Burned=flame, Poisoned=skull)

### Animations

- Prioritize CSS-only transitions (`transition: all 0.2s`)
- Card hover lift (`translateY`), button glow (`box-shadow`)
- Turn indicator: subtle pulse when it's the player's turn
- Combat log: auto-scroll smooth
- Avoid heavy JS animations — prefer CSS `transition` and `@keyframes`

## Angular 22 Specifics

- `withFetch()` is deprecated — Fetch API is now the default HTTP transport
- `ComponentFactoryResolver` and `ComponentFactory` are removed — use `createComponent()` or `ViewContainerRef.createComponent()` directly
- `provideRoutes()` is removed — use `provideRouter()`
- `ChangeDetectorRef.checkNoChanges` is removed — use `fixture.detectChanges()` in tests
- `paramsInheritanceStrategy` defaults to `'always'` — child routes inherit params from all parent routes by default
- Node.js ≥ 22.22.0 and TypeScript ≥ 6.0 are required

### Accessibility

- Semantic HTML before ARIA
- Visible focus states on all interactive elements
- `prefers-reduced-motion` support
- 44px+ touch targets on mobile/tablet
- Color contrast ratios meeting WCAG AA
