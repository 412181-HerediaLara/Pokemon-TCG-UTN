# DESIGN.md — Deck Builder (Cyber Anime / Competitive TCG)

## OBJETIVO

Este documento describe exclusivamente el sistema visual, experiencia de usuario y comportamiento visual del módulo **Deck Builder**.

No describe lógica de negocio ni implementación Angular.

El objetivo es que cualquier agente de IA (OpenCode, Claude Code, Cursor, Windsurf o Copilot) pueda recrear la interfaz con precisión visual.

---

# VISUAL TARGET

La interfaz debe parecer una herramienta profesional para construcción de mazos competitivos.

Inspiraciones:

* Pokémon TCG Live
* Yu-Gi-Oh Master Duel
* Legends of Runeterra Deck Builder
* Honkai Star Rail UI
* Zenless Zone Zero UI

La aplicación NO debe parecer:

* Pixel Art
* Retro Arcade
* GameBoy
* Dashboard corporativo

La sensación visual debe transmitir:

* Precisión
* Tecnología avanzada
* Claridad
* Legibilidad
* Competencia

---

# TECNOLOGÍAS

Framework:

* Angular 22

Estilos:

* Tailwind CSS

Tipografía:

* Rajdhani
* Inter

---

# SISTEMA TIPOGRÁFICO

## Headings

Font:

Rajdhani

Weight:

700

Transform:

UPPERCASE

Tracking:

0.12em

### Tamaños

Hero:

32px

Section:

24px

Subsection:

20px

Card Labels:

14px

---

## Body

Font:

Inter

Weight:

400

Tamaños:

16px
14px
12px

---

# SISTEMA DE COLORES

## Background

Primary:

#0B0C10

Secondary:

#1F2833

Elevated:

#25303D

---

## Accents

Primary:

#45A29E

Active:

#66FCF1

Success:

#4ADE80

Warning:

#F59E0B

Error:

#EF4444

---

## Text

Primary:

#ECECF0

Secondary:

#9CA3AF

Disabled:

#6B7280

---

## Borders

Default:

rgba(69,162,158,.30)

Active:

rgba(102,252,241,.70)

Error:

rgba(239,68,68,.60)

---

# GLASSMORPHISM SYSTEM

Todos los paneles utilizan:

background:

rgba(31,40,51,.60)

backdrop-filter:

blur(12px)

border:

1px solid rgba(69,162,158,.30)

box-shadow:

0 0 15px rgba(69,162,158,.10)

border-radius:

16px

---

# LAYOUT GENERAL

## Floating Summary Bar

Ubicación:

Parte superior

Contenido:

* Nombre del mazo
* Set activo
* Contador de cartas
* Botón Save

Distribución:

justify-between

Altura mínima:

88px

---

# ESTRUCTURA PRINCIPAL

Grid:

2 columnas

```text
┌───────────────────────────────────────┐
│ SUMMARY BAR                           │
└───────────────────────────────────────┘

┌─────────────────┬─────────────────────┐
│                 │                     │
│ CARD EXPLORER   │ VALIDATION PANEL    │
│                 │ CURRENT DECK        │
│                 │                     │
└─────────────────┴─────────────────────┘
```

Relación:

65 / 35

---

# CARD EXPLORER

## Objetivo

Mostrar únicamente cartas pertenecientes al set:

XY1

---

## Barra de filtros

Componentes:

* Search Input
* Type Filter
* Stage Filter

Altura:

56px

Gap:

16px

---

## Search Input

Placeholder:

Search XY1 registry...

Estados:

Default
Hover
Focus
Disabled

Focus:

border-color: #66FCF1

box-shadow:

0 0 12px rgba(102,252,241,.25)

---

## Type Filter

Opciones:

* All
* Pokémon
* Trainer
* Energy

---

## Stage Filter

Opciones:

* All
* Basic
* Stage 1
* Stage 2

---

# CARD GRID

Scroll vertical

Responsive:

Desktop:

6 columnas

Laptop:

5 columnas

Tablet:

4 columnas

---

# CARD TILE

Aspect Ratio:

2.5 / 3.5

Border Radius:

12px

Overflow:

hidden

---

## Hover

transform:

scale(1.04)

border:

#66FCF1

box-shadow:

0 0 15px rgba(102,252,241,.30)

cursor:

pointer

duration:

200ms

---

## Selected

border:

#66FCF1

shadow:

0 0 25px rgba(102,252,241,.50)

---

## Quantity Badge

Ubicación:

top-right

Color:

#66FCF1

Texto:

#0B0C10

Forma:

circle

---

# VALIDATION PANEL

Ubicación:

columna derecha

Orden:

1. Validation Alerts
2. Current Deck

---

# VALIDATION ALERTS

Objetivo:

Mostrar errores persistentes.

Estados:

ERROR
WARNING
SUCCESS

---

## ERROR

Background:

rgba(127,29,29,.40)

Border:

rgba(239,68,68,.50)

Título:

#EF4444

---

## WARNING

Background:

rgba(120,53,15,.40)

Border:

rgba(245,158,11,.50)

Título:

#F59E0B

---

## SUCCESS

Background:

rgba(20,83,45,.40)

Border:

rgba(74,222,128,.50)

Título:

#4ADE80

---

# VALIDACIONES OBLIGATORIAS

Mostrar en tiempo real:

* Deck must contain exactly 60 cards
* Missing Basic Pokémon
* Maximum 4 copies exceeded
* Maximum 1 ACE SPEC card allowed

---

# CURRENT DECK

Lista vertical.

Mostrar:

* Miniatura
* Nombre
* Tipo
* Stage
* Cantidad

---

# DECK ROW

Altura:

64px

Hover:

background:

rgba(11,12,16,.60)

border-color:

rgba(69,162,158,.30)

transition:

200ms

cursor:

pointer

---

# CONTADOR DE COPIAS

Color normal:

#66FCF1

Error:

#EF4444

Ejemplo:

x2

x4

x12

---

# SAVE BUTTON

Texto:

SAVE & VALIDATE

Altura:

48px

Background:

linear-gradient(
90deg,
#45A29E,
#66FCF1
)

Texto:

#0B0C10

Font:

Rajdhani

Weight:

700

Uppercase

---

## Hover

box-shadow:

0 0 20px rgba(102,252,241,.40)

---

## Disabled

opacity:

0.5

cursor:

not-allowed

---

# CARD INSPECTION MODAL

Se abre al seleccionar una carta.

Overlay:

rgba(11,12,16,.80)

backdrop-filter:

blur(10px)

---

## Layout

2 columnas

Izquierda:

Carta ampliada

Derecha:

Información completa

---

## Información

Pokémon:

* Nombre
* HP
* Tipo
* Stage
* Ataques
* Debilidad
* Resistencia
* Coste de retirada

Trainer:

* Nombre
* Tipo
* Descripción

Energy:

* Nombre
* Tipo
* Descripción

---

# BOTONES DEL MODAL

Primary:

Add To Deck

Secondary:

Remove

---

# MICROINTERACCIONES

Todos los componentes interactivos deben implementar:

Estados:

* Default
* Hover
* Active
* Focus
* Disabled
* Success
* Error

Duración:

150ms–250ms

Timing:

ease-out

---

# EMPTY STATES

## Card Explorer

"No cards match current filters"

---

## Current Deck

"Deck is currently empty"

---

## Validation

"No validation issues detected"

---

# RESPONSIVE

Desktop:

1440+

Laptop:

1024+

Tablet:

768+

Mobile:

sidebar colapsable

filtros apilados verticalmente

deck roster mediante drawer lateral

---

# REGLA FINAL

La interfaz debe priorizar:

1. Legibilidad
2. Validación inmediata
3. Velocidad de navegación
4. Jerarquía visual
5. Claridad competitiva

Toda decisión visual debe favorecer la construcción eficiente de mazos competitivos.
