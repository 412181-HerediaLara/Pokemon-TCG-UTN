---
name: javadoc
description: >
  Use this skill when writing, reviewing, or generating Javadoc documentation
  for Java classes, methods, and fields. Covers Javadoc structure, tags,
  formatting conventions, and best practices for public API documentation.
---

# Java Documentation (Javadoc) Best Practices

Your goal is to help me write clean, standardized, and professional Javadoc comments for all Java components.

---

## Scope of Documentation
* **Public & Protected:** All public and protected members **must** be documented using Javadoc.
* **Private & Package-Private:** Document private and package-private members if they are complex, carry heavy business logic, or are not self-explanatory.

---

## Structure & Descriptions
* **Summary Description:** The first sentence of the Javadoc comment is the summary. It must be a concise description of what the method/class does and **must end with a period**.
* **Method Parameters:** Use `@param` followed by the parameter name. The description must start with a lowercase letter and **must not end with a period**.
* **Type Parameters (Generics):** Use `@param <T>` to document type parameters in generic classes, interfaces, or methods.
* **Return Values:** Use `@return` to describe the return value of the method.
* **Exceptions:** Use `@throws` or `@exception` to document any checked or runtime exceptions thrown by the method.

---

## Formatting & Code Examples
* **Inline Code:** Use `{@code ...}` for inline code snippets, variable names, or literal values.
* **Code Blocks:** Use `<pre>{@code ... }</pre>` for multi-line code examples within the documentation.

---

## Inheritance & Metadata
* **Documentation Inheritance:** Use `{@inheritDoc}` to inherit Javadoc comments from base classes or interfaces. *Note: If there is a major behavioral change, document the differences explicitly instead.*
* **References:** Use `@see` to provide links or references to other types, methods, or external documentation.
* **Metadata Tags:**
  * Use `@since` to specify the version when the feature was introduced (e.g., `@since 1.0.0`).
  * Use `@version` to specify the current version of the component.
  * Use `@author` to specify the author of the code.

---

## Deprecation
* **Obsolete Code:** Use `@deprecated` to mark a member as obsolete. You **must** provide a descriptive alternative or explanation on what to use instead.
