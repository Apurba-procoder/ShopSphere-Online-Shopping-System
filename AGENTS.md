# AGENTS.md — ShopSphere Development Rules

> **These rules are permanent and apply to every agent, contributor, and AI assistant working on this project.**
> Do not override, ignore, or work around any rule without explicit written approval.

---

## Project Overview

**ShopSphere** is a full-stack Online Shopping System.

| Item | Value |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot, Spring MVC |
| Templating | Thymeleaf |
| Security | Spring Security |
| Persistence | JPA / Hibernate / MySQL |
| Build | Maven |

---

## Technology Stack

Do **not** change, replace, or add to the technology stack without:

1. Explaining the reason in full.
2. Obtaining explicit approval before making any change.

---

## Architecture Rules

1. **Layered architecture is mandatory.** Every feature must fit into the established layers.
2. **Separation of concerns** — keep controllers, services, repositories, entities, DTOs, and configurations in their own dedicated packages. Never mix responsibilities across layers.
3. **Business logic belongs in service classes only.** Controllers must not contain business logic. Repositories must not contain business logic.
4. **Use dependency injection** via Spring (`@Autowired`, constructor injection, or `@Service`/`@Repository`/`@Component` annotations). Never manually instantiate service or repository beans.
5. **Proper exception handling is required.** Use `@ControllerAdvice` / `@ExceptionHandler` for global error handling. Do not swallow exceptions silently.
6. **Use DTOs** for all form submissions, API request/response bodies, and data passed between layers. Do not expose JPA entities directly to the view layer.
7. **Use `@Transactional`** for all order, payment, and inventory operations. Any multi-step write that must be atomic must be wrapped in a transaction.
8. **Maintain the original DFD process hierarchy.** New features must fit within the existing Data Flow Diagram structure. Do not restructure process flows without approval.
9. **Map database entities to the D1–D8 data-store groups.** Every new entity must be assigned to the correct data-store group and documented accordingly.

---

## Functional Rules

1. **No fake frontend functionality.** Every button, form, and action must be backed by a real backend operation. Do not use JavaScript stubs or hardcoded responses to simulate behaviour.
2. **Important operations must use backend services.** Cart updates, order placement, payment processing, inventory changes, and user management must always go through service-layer methods.
3. **Persist real application state in MySQL.** No in-memory state may substitute for database persistence for any user-facing feature.
4. **Validate inputs on the server side.** Use Bean Validation (`@Valid`, `@NotNull`, `@Size`, etc.) and manual checks in service methods. Never rely solely on client-side validation.
5. **Enforce role-based authorization.** Use Spring Security method security (`@PreAuthorize`, `@Secured`) and HTTP security configuration to gate every route by role.
6. **Customers must never access seller or admin functions.** Any endpoint or view restricted to `ROLE_SELLER` or `ROLE_ADMIN` must actively reject `ROLE_CUSTOMER` requests with an appropriate error or redirect.
7. **Sellers must not modify other sellers' products.** Every product write operation must verify that the authenticated seller is the owner of the product before proceeding.
8. **Stock quantities must never become negative.** Any inventory decrement must check available stock first. Throw a meaningful business exception if stock is insufficient; never allow negative values to be saved.

---

## Security Rules

- **Hash all passwords** using BCrypt (`BCryptPasswordEncoder`). Plain-text passwords must never be stored or logged.
- **Do not store actual payment card numbers or CVV values** anywhere in the database, logs, or application memory. Use tokenisation or redirect to a payment gateway.
- **Never commit real credentials or secrets** to source control. Use environment variables, `application-local.properties` (git-ignored), or a secrets manager.
- **Protect all sensitive routes** with Spring Security configuration. Admin, seller, and account management routes must require authentication and the correct role.
- **Maintain CSRF protection.** Do not disable CSRF globally. If a specific endpoint genuinely requires CSRF to be disabled (e.g. a webhook), document the reason inline.
- **Validate and sanitize all user input** to prevent XSS, SQL injection, and path traversal. Use parameterised queries (JPA/Hibernate handles this); never concatenate user input into JPQL or native SQL strings.

---

## Quality Rules

- **Use readable code and meaningful names.** Classes, methods, variables, and fields must clearly communicate their purpose.
- **Avoid duplicate business logic.** Extract shared logic into a service method or utility class rather than copying it.
- **Do not delete working features to introduce a new feature.** If a new feature conflicts with an existing one, resolve the conflict explicitly and document it.
- **Write tests for all new business logic.** Unit tests for services, integration tests for repositories and controllers where appropriate.
- **Run the relevant tests after every change.** Confirm tests pass before reporting completion. Never report a test result without having executed it.
- **Fix all compilation and runtime errors** before moving on. Do not leave broken code in the codebase.
- **Never report a test as passed without actually executing it.**

---

## Visual / UI Rules

- **Build a polished, modern, responsive interface.** The UI must look production-ready, not like a prototype.
- **Maintain consistent spacing, typography, and colours** across all pages. Follow the established design tokens and CSS variables.
- **Use reusable Thymeleaf fragments** (`th:replace`, `th:insert`) for headers, footers, navigation, and other repeated UI components. Do not duplicate markup.
- **Ensure mobile and desktop responsiveness.** Every page must be usable on both small and large screens. Test at common breakpoints.
- **Include loading, empty, and error states** for every dynamic section. A list that can be empty must show an appropriate empty-state message. An operation that can fail must show a user-friendly error.
- **Avoid unfinished placeholder pages.** Every page that is linked to from the navigation or any other page must be complete and functional.

---

## Workflow Rules

1. **Inspect existing files before editing.** Read the relevant controllers, services, templates, and configurations before writing any code.
2. **Work in small, verifiable milestones.** Complete and test one coherent unit of work before starting the next.
3. **Explain all database changes.** Any new table, column, index, or constraint must be described — including why it is needed and how it relates to the D1–D8 data-store groups.
4. **Protect existing working features.** A change that breaks an existing feature is not acceptable, even if the new feature works correctly.
5. **Provide a summary of modified files** at the end of every task, listing each file changed and briefly what was changed and why.
6. **Update README and test documentation** whenever a new feature, endpoint, or configuration option is added.

---

## Quick Reference — Package Structure

```
com.shopsphere
├── config/          # Spring Security, MVC, and other configuration classes
├── controller/      # Spring MVC controllers (no business logic)
├── service/         # Business logic (interfaces + implementations)
├── repository/      # Spring Data JPA repositories
├── entity/          # JPA entity classes (mapped to D1–D8 data stores)
├── dto/             # Data Transfer Objects for forms and API payloads
└── exception/       # Custom exceptions and global exception handler
```

---

## Quick Reference — Role Hierarchy

| Role | Permitted Actions |
|---|---|
| `ROLE_CUSTOMER` | Browse, search, cart, checkout, order history, account settings |
| `ROLE_SELLER` | All customer actions + manage own products, view own orders |
| `ROLE_ADMIN` | All seller actions + manage all users, all products, site settings |

---

*Last updated: 2026-11-28*
