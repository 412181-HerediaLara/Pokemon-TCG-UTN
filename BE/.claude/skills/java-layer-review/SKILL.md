---
name: java-layer-review
description: >
  Use this skill to review and validate Java class structure across layers (Entity, Model, DTO)
  in Spring Boot projects. Triggers when the user shares Java classes and asks whether the
  structure, annotations, or design is correct — even if they don't say "review my layers"
  explicitly. Also triggers for questions like "is this class correct?", "should I use @Data here?",
  "what annotations does this need?", "is this a good entity/model/dto?", or when the user pastes
  any Java class that belongs to one of these layers. Always use this skill before answering
  annotation or layer-design questions in Java Spring Boot projects.
---

# Java Layer Review — Entity / Model / DTO

## Context

This skill validates Java class structure across the three standard layers of a Spring Boot
backend, using Java 21 conventions and Lombok. It checks annotations, field types, naming,
and layer responsibilities — and always considers the **purpose and context** of the class,
not just a mechanical checklist.

---

## Layer Responsibilities

### Entity
- Maps directly to a database table (JPA / Hibernate)
- Owns persistence concerns: `@Id`, `@Column`, `@Table`, relationships
- **Must not** contain business logic
- **Must not** expose mutable state freely

### Model (Domain)
- Represents the business concept in memory
- Used by services and game logic
- Two subtypes:
  - **Value object** (pure data, no invariants) → `@Data` is fine
  - **Behavioral** (has methods like `applyDamage`, `isKnockedOut`) → protect state, avoid `@Setter`

### DTO (Data Transfer Object)
- Carries data across boundaries (controller ↔ frontend, service ↔ external API)
- No logic, just fields
- Must be serializable/deserializable by Jackson

---

## Annotation Rules by Layer

### Entity
```
✅ Required:    @Getter, @NoArgsConstructor (JPA spec)
✅ Recommended: @AllArgsConstructor (for builder/factory use)
✅ OK:          @ToString (exclude lazy relations), @Builder
❌ Avoid:       @Data (includes @Setter and broken @EqualsAndHashCode)
❌ Avoid:       @EqualsAndHashCode (unless overriding with id-only)
❌ Avoid:       @Setter (breaks JPA invariants)
❌ Avoid:       @ToString on fields with @OneToMany / @ManyToOne (LazyInitializationException)
```

### Model
```
Value object (no invariants):
  ✅ @Data, @NoArgsConstructor, @AllArgsConstructor, @Builder

Behavioral (has methods / protected state):
  ✅ @Getter, @AllArgsConstructor
  ❌ @Data (exposes setters that bypass business logic)
```

### DTO
```
✅ Required:    @Data, @NoArgsConstructor, @AllArgsConstructor, @Builder
   Reason:      Jackson needs @NoArgsConstructor to deserialize JSON.
                @Builder needs @AllArgsConstructor to compile.
                Without both, deserialization silently fails or throws.
❌ Avoid:       @Builder alone without @NoArgsConstructor
```

---

## Field Type Rules

| Field | Wrong | Correct | Reason |
|---|---|---|---|
| Numeric game values (hp, damage) | `String hp` | `int hp` | Math operations, comparisons |
| Collections | `null` default | initialized (`new ArrayList<>()`) | Avoid NPE on iteration |
| Map in @Builder class | uninitialized | `@Builder.Default private Map<...> x = new HashMap<>()` | Builder leaves field null without this |
| Enums | `String status` | `StatusCondition status` | Type safety, exhaustive switch |
| IDs | `Long id` (autoincrement) | `String id` (UUID or external) | When id comes from external source (e.g. PokeAPI) |

---

## JPA-Specific Rules

### Inheritance
```
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
  → @Table only on the ROOT class. Subclasses must NOT have @Table.
  → Each subclass needs @DiscriminatorValue("VALUE")

@Inheritance(strategy = InheritanceType.JOINED)
  → Each subclass CAN have @Table for its own joined table.
```

### Collections in Entities
```
@ElementCollection               → for List<String> or List<@Embeddable>
@CollectionTable(name="...",     → always name it explicitly
  joinColumns=@JoinColumn(...))  → always specify the FK column

@OneToMany / @ManyToOne          → for relationships to other @Entity classes
```

### Embeddables
```
@Embeddable  → class has no @Id, lives inside another entity
@Embedded    → field in the owning entity (optional if JPA detects it)
Used with @ElementCollection for collections of embeddables.
Do NOT use @Entity + @ElementCollection together — pick one.
```

---

## Review Checklist

When a class is shared, evaluate in this order:

1. **Layer identification** — which layer is this? (Entity / Model / DTO / unclear)
2. **Annotation audit** — are the Lombok annotations correct for this layer?
3. **Field types** — are numeric fields `int/double`, not `String`? Are collections initialized?
4. **JPA correctness** (Entity only):
   - Correct `@Table` placement relative to inheritance strategy?
   - `@DiscriminatorValue` present on subclasses?
   - `@ElementCollection` paired with `@CollectionTable`?
   - `@Embeddable` vs `@Entity` used correctly?
5. **Layer responsibility** — does it contain logic/annotations that belong to a different layer?
6. **Builder safety** — if `@Builder` is present, are `Map`/`List` fields using `@Builder.Default`?
7. **Jackson safety** (DTO only) — is `@NoArgsConstructor` present for deserialization?

---

## Common Mistakes

### @Data on Entity
```java
// ❌ Wrong
@Data
@Entity
public class UserEntity { ... }

// ✅ Correct
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
public class UserEntity { ... }
```

### @Builder without @NoArgsConstructor on DTO
```java
// ❌ Wrong — Jackson can't deserialize this
@Data
@Builder
public class CreateGameDto { ... }

// ✅ Correct
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateGameDto { ... }
```

### @Table on subclass with SINGLE_TABLE
```java
// ❌ Wrong — ignored or causes issues
@Entity
@Table(name = "pokemon_cards")   // ← wrong, parent already defines the table
@DiscriminatorValue("POKEMON")
public class PokemonCardEntity extends CardEntity { ... }

// ✅ Correct
@Entity
@DiscriminatorValue("POKEMON")
public class PokemonCardEntity extends CardEntity { ... }
```

### String hp on game entity
```java
// ❌ Wrong — can't do math
private String hp;

// ✅ Correct
private int hp;
```

### Map field in @Builder class without @Builder.Default
```java
// ❌ Wrong — map is null when built without setting this field
@Builder
public class Attack {
    private Map<String, Integer> energyCost;
}

// ✅ Correct
@Builder
public class Attack {
    @Builder.Default
    private Map<String, Integer> energyCost = new HashMap<>();
}
```

### @ToString with lazy relation
```java
// ❌ Triggers LazyInitializationException outside a session
@ToString
@Entity
public class PlayerStateEntity {
    @OneToMany
    private List<ActiveCardEntity> hand;  // lazy by default
}

// ✅ Exclude lazy fields from toString
@ToString(exclude = "hand")
@Entity
public class PlayerStateEntity { ... }
```

---

## Output Format

For each class reviewed, respond with:

1. **Layer**: identified layer
2. **Issues found**: list each problem with a brief explanation
3. **Corrected class**: full corrected code block
4. **Notes**: any design observations worth discussing (not hard errors)

If the class is correct, say so explicitly and explain why each decision is valid.
Always consider context — a `@Setter` might be intentional, a `String` id might be
correct if it comes from an external API. Ask before assuming something is wrong.
