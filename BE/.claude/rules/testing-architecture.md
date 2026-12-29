# Testing Architecture & Code Coverage Best Practices

Your goal is to help me design a robust, isolated testing architecture and achieve high code coverage metrics using JUnit 5, Mockito, and JaCoCo.

---

## 1. Testing Architecture & Isolation
* **Unit Test Isolation:** Unit tests must focus strictly on the class under test. All external dependencies (Repositories, RestTemplates, external Services) **must be mocked** using Mockito.
* **No Spring Context in Unit Tests:** Do not use `@SpringBootTest` or `@Autowired` for unit tests. Use Mockito's `@Mock` and `@InjectMocks` alongside the `MockitoExtension`.
* **Test Slices for Integration:** Use targeted Spring test slices only when testing framework integration:
  * `@DataJpaTest` for database repositories and custom queries.
  * `@WebMvcTest` for controller routing, serialization, and HTTP status codes.
* **Predictable State:** Ensure all tests are idempotent and self-contained. Never let state from one test leak into another.

---

## 2. JaCoCo & Coverage Strategies
* **Target Metrics:** Aim for at least **80% line and branch coverage** in core business logic components.
* **Branch Coverage Priority:** Focus heavily on conditional logic (`if`, `switch`, `ternary operators`). Testing multiple paths within a method is crucial to satisfy JaCoCo branch metrics.
* **Exclusions:** Do not waste coverage efforts on boilerplate code. Exclude the following from JaCoCo metrics (or configure exclusion patterns in `pom.xml`):
  * Configuration classes (`@Configuration`).
  * DTOs / Java Records / Data Models with only getters/setters.
  * Exception definitions and constants.

---

## 3. Test Case Design (Happy Path vs. Edge Cases)
* **The Happy Path:** Write at least one test case demonstrating the expected successful behavior of the method.
* **Edge Cases and Boundaries:** Actively test boundary conditions (e.g., zero, negative values, empty lists, null checks).
* **Exception Testing:** Every business rule violation that throws a custom exception **must** be tested using `assertThrows`. Verify that the exception message and properties are correct.

---

## 4. Code Generation Patterns (Do's and Don't's)

### ❌ DO NOT Generate Tests Like This (Fragile & Heavy)
```java
@SpringBootTest // Bad: Loads the entire application context for a single service test
class CardServiceTest {
    @Autowired
    private CardService cardService; // Bad: Field injection breaks isolation
}
