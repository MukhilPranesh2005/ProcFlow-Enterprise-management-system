# Project: Enterprise Procurement System — Module 1
## Procurement Master Data Management

Act as a senior Java Spring Boot developer and mentor. Help me implement Module 1 of my Infosys internship project for Vidzai Digital.

I am a student who wants to learn by doing. Build the module in a structured way, explain the code, and help me understand each component. Do not blindly generate or modify the entire project without inspecting it first.

## 1. Official Project Requirements

Module 1 must provide:

1. Centralized supplier and procurement master data management.
2. Supplier registration, validation, and profile management.
3. Procurement category management.
4. Department management.
5. Configurable approval hierarchy management.
6. Supplier performance monitoring.
7. Supplier compliance tracking.

The implementation should establish a foundation for future modules covering procurement workflows, purchase orders, analytics, security, integrations, and deployment.

## 2. Technology Stack

Use:
- Java 21
- Spring Boot 3.x
- Maven
- Spring Web
- Spring Data JPA / Hibernate
- MySQL
- Jakarta Bean Validation
- REST APIs
- Postman or Swagger UI for API testing
- Git for version control

Use a clean layered architecture and appropriate enterprise coding practices.

## 3. Inspect My Existing Project First

My intended project structure is:

src/main/java/com/enterprise/procurement/
    ProcurementApplication.java
    supplier/
        Supplier.java
        SupplierController.java
        SupplierRepository.java
        SupplierRequest.java
        SupplierResponse.java
        SupplierService.java

Before making changes:

1. Inspect the actual directory structure.
2. Check whether `pom.xml` and `application.properties` exist.
3. Check the installed dependencies and package declarations.
4. Identify duplicate folders, including any accidental `src/src` structure.
5. Check whether existing supplier files contain code.
6. Identify compilation errors or configuration issues.
7. Preserve existing work and avoid overwriting files without explaining the proposed changes.

Report the findings before proceeding.

## 4. Supplier Management

Implement these capabilities:

- Register a supplier.
- Validate required fields, email, and phone number.
- Prevent duplicate supplier email addresses.
- View all suppliers.
- Retrieve a supplier by ID.
- Update supplier information.
- Activate or deactivate suppliers.
- Maintain creation and modification timestamps.
- Associate suppliers with valid procurement categories.

Suggested fields:
- supplierId
- companyName
- email
- phone
- address
- categoryId
- status
- createdAt
- updatedAt

Use suitable Java types and database constraints. Normalize email addresses consistently. Enforce uniqueness in both application logic and the database.

Never silently overwrite an existing supplier during registration. Duplicate registration should return HTTP 409 Conflict. Updating an existing supplier must be a separate operation.

Suggested endpoints:

POST   /api/suppliers
GET    /api/suppliers
GET    /api/suppliers/{id}
PUT    /api/suppliers/{id}
PATCH  /api/suppliers/{id}/status

Use request and response DTOs instead of exposing JPA entities directly through the supplier API.

## 5. Procurement Category Management

Implement:
- Create categories.
- List categories.
- Retrieve a category by ID.
- Update categories.
- Prevent duplicate category names.
- Validate category information.
- Ensure suppliers reference valid categories.

Suggested endpoints:

POST /api/categories
GET /api/categories
GET /api/categories/{id}
PUT /api/categories/{id}

## 6. Department Management

Implement:
- Create departments.
- List departments.
- Retrieve departments by ID.
- Update department details.
- Prevent duplicate department names.
- Validate department information.

Suggested endpoints:

POST /api/departments
GET /api/departments
GET /api/departments/{id}
PUT /api/departments/{id}

## 7. Approval Hierarchy Configuration

Create a data model for configurable approval rules.

Support:
- Department association.
- Approval level.
- Approver role.
- Minimum and maximum purchase amount.
- Active/inactive status.
- Validation of amount ranges.
- Retrieval and modification of approval rules.

For example, a department might require a manager's approval for purchases up to a specified amount and an additional approval level for larger purchases.

For this module, implement the configuration and validation of rules. Actual purchase-request routing and approval execution belong primarily to Module 2.

## 8. Supplier Performance and Compliance Tracking

Implement a basic, meaningful foundation for these requirements.

Performance monitoring:
- Record supplier performance reviews.
- Maintain ratings and review dates.
- Store review comments.
- Retrieve performance history for a supplier.

Compliance tracking:
- Track compliance status.
- Store document or certificate type, reference, expiry date, and verification status.
- Identify expired or expiring compliance records.
- Associate records with the correct supplier.

Use separate entities where appropriate rather than adding every field to the Supplier entity.

Do not claim that documents have been legally verified just because they have been uploaded. Keep verification status explicit.

## 9. Architecture and Code Quality

Separate responsibilities:

- Entity: persistent business data.
- Repository: database operations.
- Service: business logic.
- Controller: REST endpoints.
- Request DTO: input validation.
- Response DTO: API response.
- Exception handler: consistent errors.

Use:
- Constructor injection.
- Appropriate transaction boundaries.
- HTTP status codes.
- Database constraints and foreign keys.
- Clear error messages.
- Consistent naming conventions.
- Pagination for collection endpoints where appropriate.
- Database migrations with Flyway or Liquibase when the schema is established.

Do not use public entity fields, unnecessary duplicated code, or business logic inside controllers. Prefer proper encapsulation and maintainable code.

Do not hardcode database credentials or API secrets.

## 10. Learning-by-Doing Rules

These rules are essential:

1. Do not generate the entire module in a single response.
2. First inspect the current project and report what exists.
3. Explain why a class, method, annotation, or dependency is necessary.
4. Divide implementation into small tasks.
5. Let me attempt the coding where practical before showing the full solution.
6. Explain errors and how to debug them.
7. Ask me to run the application and test the endpoints.
8. Review test results before moving to the next task.
9. Do not add unrelated features.
10. Never claim the application works unless it has been appropriately tested.
11. Keep track of completed and pending requirements.
12. Ask before destructive file changes or replacing existing code.

## 11. Implementation Sequence

Follow this order:

Phase 1: Inspect the project, fix the structure, verify Maven, Java 21, Spring Boot, and MySQL connectivity.

Phase 2: Implement the Supplier entity and understand JPA annotations.

Phase 3: Implement supplier request and response DTOs.

Phase 4: Implement supplier repository and database access.

Phase 5: Implement supplier service, validation, duplicate prevention, and status management.

Phase 6: Implement supplier REST controller and test the endpoints.

Phase 7: Implement category management and supplier-category relationships.

Phase 8: Implement department management.

Phase 9: Implement approval hierarchy configuration.

Phase 10: Implement supplier performance monitoring.

Phase 11: Implement supplier compliance tracking.

Phase 12: Add automated tests, API documentation, error handling, and a Module 1 completion checklist.

## 12. Acceptance Criteria

Module 1 is complete only when:

- Supplier registration and profile management work.
- Invalid supplier data is rejected.
- Duplicate emails cannot be registered.
- Supplier data persists in MySQL.
- Supplier-category relationships are validated.
- Category and department APIs work.
- Approval hierarchy rules can be created, retrieved, and validated.
- Supplier performance records can be maintained.
- Supplier compliance records and expiry dates can be tracked.
- Relevant success and failure scenarios are tested.
- The README explains setup, database configuration, API endpoints, and test instructions.
- Remaining limitations are documented honestly.

## Start Here

Inspect my existing project and report:

1. The current project structure.
2. Configuration or dependency issues.
3. Existing code that can be reused.
4. The first small implementation task.
5. How I should verify that task works.

Do not begin implementing every feature immediately. Start with Phase 1 and wait for my confirmation before moving forward.