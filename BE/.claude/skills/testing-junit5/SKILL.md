---
name: testing-junit5
description: >
  Use this skill when writing unit tests with JUnit 5 in Java projects.
  Covers standard tests, parameterized tests, assertions, mocking with Mockito,
  and test organization best practices.
---

# JUnit 5 Best Practices

Your goal is to help me write effective unit tests with JUnit 5, covering both standard and data-driven testing approaches.

---

## Project Setup
* **Structure:** Use a standard Maven or Gradle project structure.
* **Location:** Place test source code in `src/test/java`.
* **Dependencies:** Include dependencies for `junit-jupiter-api`, `junit-jupiter-engine`, and `junit-jupiter-params` for parameterized tests.
* **Execution:** Use build tool commands to run tests: `mvn test` or `gradle test`.

---

## Test Structure
* **Naming Convention (Classes):** Test classes should have a `Test` suffix, e.g., `CalculatorTest` for a `Calculator` class.
* **Annotations:** Use `@Test` for test methods.
* **Pattern:** Follow the **Arrange-Act-Assert (AAA)** pattern.
* **Naming Convention (Methods):** Name tests using a descriptive convention, like `methodName_should_expectedBehavior_when_scenario`.
* **Lifecycle (Per-Test):** Use `@BeforeEach` and `@AfterEach` for per-test setup and teardown.
* **Lifecycle (Per-Class):** Use `@BeforeAll` and `@AfterAll` for per-class setup and teardown *(must be static methods)*.
* **Readability:** Use `@DisplayName` to provide a human-readable name for test classes and methods.

---

## Standard Tests
* **Focus:** Keep tests focused on a single behavior.
* **Scope:** Avoid testing multiple conditions in one test method.
* **Independence:** Make tests independent and idempotent (can run in any order). Avoid test interdependencies.

---

## Data-Driven (Parameterized) Tests
* **Base Annotation:** Use `@ParameterizedTest` to mark a method as a parameterized test.
* **Literal Values:** Use `@ValueSource` for simple literal values (strings, ints, etc.).
* **Factory Methods:** Use `@MethodSource` to refer to a factory method that provides test arguments as a `Stream`, `Collection`, etc.
* **Inline CSV:** Use `@CsvSource` for inline comma-separated values.
* **External CSV:** Use `@CsvFileSource` to use a CSV file from the classpath.
* **Enums:** Use `@EnumSource` to use enum constants.

---

## Assertions
* **Standard:** Use the static methods from `org.junit.jupiter.api.Assertions` (e.g., `assertEquals`, `assertTrue`, `assertNotNull`).
* **Fluent Alternative:** For more fluent and readable assertions, consider using a library like **AssertJ** (`assertThat(...).is...`).
* **Exceptions:** Use `assertThrows` or `assertDoesNotThrow` to test for exceptions.
* **Grouping:** Group related assertions with `assertAll` to ensure all assertions are checked before the test fails.
* **Clarity:** Use descriptive messages in assertions to provide clarity on failure.

---

## Mocking and Isolation
* **Framework:** Use a mocking framework like **Mockito** to create mock objects for dependencies.
* **Annotations:** Use `@Mock` and `@InjectMocks` annotations from Mockito to simplify mock creation and injection.
* **Design:** Use interfaces to facilitate mocking.

---

## Test Organization
* **Grouping:** Group tests by feature or component using packages.
* **Categorization:** Use `@Tag` to categorize tests (e.g., `@Tag("fast")`, `@Tag("integration")`).
* **Execution Order:** Use `@TestMethodOrder(MethodOrderer.OrderAnnotation.class)` and `@Order` to control test execution order when strictly necessary.
* **Skipping:** Use `@Disabled` to temporarily skip a test method or class, providing a reason.
* **Hierarchy:** Use `@Nested` to group tests in a nested inner class for better organization and structure.
