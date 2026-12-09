# Procflow — Manage everywhere
## Enterprise Procurement System — Modules 1, 2 & 3
## Master Data, Workflow Engine & Purchase Order Management

**Infosys Internship Project — Vidzai Digital**  
**Technology Stack:** Java 21 LTS | Spring Boot 3.3.4 | Spring Security | Spring Data JPA | H2 In-Memory DB / PostgreSQL | Hibernate Validator | OpenAPI 3 (Swagger UI) | Maven Wrapper

---

### 1. Executive Summary

This enterprise procurement platform delivers three integrated core pillars:

1. **Module 1: Master Data Management (MDM)**:
   - Centralized suppliers, categories, departments, approval hierarchies, performance evaluations, and compliance tracking.
2. **Module 2: Procurement Workflow Automation Engine**:
   - Requisition creation with line item pricing and automated code generation (`PR-YYYY-XXXXX`).
   - Dynamic multi-level approval routing resolved against tiered hierarchies.
   - Automated spend and compliance review exception handling (`FLAGGED_FOR_COMPLIANCE`).
   - Real-time workflow monitoring (% completion, pending approver inbox, audit history).
3. **Module 3: Purchase Order Management System**:
   - Automated PO generation from approved requisitions with financial calculations (subtotal, GST/tax, shipping, discounts).
   - End-to-end PO lifecycle management (`DRAFT` → `ISSUED` → `CONFIRMED` → `PARTIALLY_DELIVERED` → `DELIVERED` → `CLOSED` / `CANCELLED`).
   - Goods Receipt Note (GRN) recording, quantity reconciliation, and over-receipt prevention.
   - Real-time fulfillment tracking, delivery overdue alerts, and enterprise-wide spend metrics.

---

### 2. Architectural Design

```
com.enterprise.procurement
├── EnterpriseProcurementApplication.java       # Spring Boot main bootstrap (@EnableJpaAuditing)
├── common
│   ├── exception                               # Global RestControllerAdvice & custom exception hierarchy
│   │   ├── BusinessRuleException.java
│   │   ├── DuplicateResourceException.java
│   │   ├── GlobalExceptionHandler.java
│   │   ├── InvalidStatusTransitionException.java
│   │   └── ResourceNotFoundException.java
│   └── response                                # Standardized API envelopes
│       ├── ApiErrorResponse.java
│       └── ApiResponse.java
├── config
│   ├── DataInitializer.java                   # Realistic startup seed data for demo/evaluation
│   └── OpenApiConfig.java                     # OpenAPI 3 / Swagger documentation metadata
├── supplier                                    # Supplier master records & lifecycle
│   ├── RiskTier.java                           (LOW, MEDIUM, HIGH)
│   ├── Supplier.java                           (JPA Entity with audits & indexes)
│   ├── SupplierController.java                 (REST endpoints)
│   ├── SupplierRepository.java                 (Custom search & duplicate checks)
│   ├── SupplierRequest.java                    (Bean validation annotations)
│   ├── SupplierResponse.java                   (Clean projection DTO)
│   ├── SupplierService.java                    (Service interface)
│   ├── SupplierServiceImpl.java                (Business rules & state machine)
│   ├── SupplierStatus.java                     (DRAFT, PENDING_APPROVAL, ACTIVE, etc.)
│   └── SupplierStatusUpdateRequest.java
├── category                                    # Hierarchical category trees & spending limits
├── department                                  # Department entities, cost centers & budget limits
├── approval                                    # Configurable tiered approval matrices & chain resolution
├── performance                                 # Quality, delivery & responsiveness evaluations
├── compliance                                  # Compliance certifications, verification & expiry alerts
├── requisition                                 # Module 2: Workflow Automation Engine
│   ├── RequisitionPriority.java                (LOW, MEDIUM, HIGH, URGENT)
│   ├── RequisitionStatus.java                  (DRAFT, SUBMITTED, PENDING_APPROVAL, APPROVED, etc.)
│   ├── StepStatus.java                         (WAITING, PENDING, APPROVED, REJECTED, REVISED)
│   ├── PurchaseRequisition.java                (Root aggregate entity with lines, steps & audit logs)
│   ├── PurchaseRequisitionItem.java            (Line items with pricing and unit calculations)
│   ├── RequisitionApprovalStep.java            (Sequential multi-tier approval step)
│   ├── RequisitionAuditLog.java                (Immutable timeline & governance trail)
│   ├── PurchaseRequisitionRepository.java      (Search, approver inbox, and PO readiness queries)
│   ├── RequisitionApprovalStepRepository.java
│   ├── RequisitionAuditLogRepository.java
│   ├── dto/                                    # Request/Response/Progress DTOs
│   ├── RequisitionService.java                 # Core workflow engine interface
│   ├── RequisitionServiceImpl.java             # Routing, multi-tier state machine, exception checks
│   └── RequisitionController.java              # REST endpoints for requisitions & approvals
└── order                                       # Module 3: Purchase Order Management System
    ├── OrderStatus.java                        (DRAFT, ISSUED, CONFIRMED, PARTIALLY_DELIVERED, DELIVERED, CLOSED, CANCELLED)
    ├── PurchaseOrder.java                      (PO aggregate with financial totals & fulfillment metrics)
    ├── PurchaseOrderItem.java                  (Line item with ordered/received/rejected quantities)
    ├── GoodsReceipt.java                       (GRN receipt entity with carrier, delivery note, receiver)
    ├── GoodsReceiptItem.java                   (GRN item with inspected & rejected counts)
    ├── OrderAuditLog.java                      (Order lifecycle timeline)
    ├── PurchaseOrderRepository.java            (Custom search, spend sum, overdue query)
    ├── GoodsReceiptRepository.java
    ├── dto/                                    # Requests, Responses, Fulfillment Summary & Metrics DTOs
    ├── PurchaseOrderService.java               # Lifecycle, GRN recording, and analytics interface
    ├── PurchaseOrderServiceImpl.java           # PO generation from PR, fulfillment engine, over-receipt check
    └── PurchaseOrderController.java            # REST endpoints for POs, GRN, fulfillment & metrics
```

---

### 3. Quick Start & Execution

#### Prerequisites
- **Java 21 LTS** installed on your system.
- Maven is bundled within the repository via `mvnw` / `mvnw.cmd` (no external installation required).

#### Run the Application
In your terminal (PowerShell or Command Prompt):
```powershell
.\mvnw.cmd spring-boot:run
```

#### Run Automated Integration Tests
```powershell
.\mvnw.cmd test
```

---

### 4. Interactive Consoles & Documentation

On first visit, open `http://localhost:8081/` to sign in or register. Registration requires a valid email, a unique username, and a password of at least 12 characters. Passwords are BCrypt-hashed and stored in the `app_users` table. The Procflow dashboard requires an authenticated session; the header's **Sign out** action ends the session. The configured H2 database is in-memory, so local accounts are cleared when the application restarts.

When the application starts on port `8081`:

| Interface | URL | Description |
|---|---|---|
| **Swagger UI** | [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html) | Interactive API exploration and test runner |
| **OpenAPI JSON** | [http://localhost:8081/v3/api-docs](http://localhost:8081/v3/api-docs) | Machine-readable OpenAPI 3 schema |
| **H2 Database Console** | [http://localhost:8081/h2-console](http://localhost:8081/h2-console) | JDBC URL: `jdbc:h2:mem:procurement_db`, User: `sa`, Password: *(empty)* |
| **Actuator Health** | [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health) | Application health & uptime metrics |

---

### 5. API Reference Summary

#### 5.1 Supplier Management (`/api/v1/suppliers`)
- `POST /api/v1/suppliers`: Register a new supplier in `DRAFT` status (auto-generates code `SUP-XXXXX`).
- `GET /api/v1/suppliers`: List suppliers with pagination, search, status, and risk tier filters.
- `GET /api/v1/suppliers/{id}`: Get supplier by primary key.
- `GET /api/v1/suppliers/code/{code}`: Get supplier by unique code (e.g., `SUP-00101`).
- `PUT /api/v1/suppliers/{id}`: Update supplier profile.
- `PATCH /api/v1/suppliers/{id}/status`: Transition status (`DRAFT` → `PENDING_APPROVAL` → `ACTIVE`).
- `DELETE /api/v1/suppliers/{id}`: Soft-delete / decommission a supplier.

#### 5.2 Category Management (`/api/v1/categories`)
- `POST /api/v1/categories`: Create a category (supports `parentCategoryId`).
- `GET /api/v1/categories`: Paginated search.
- `GET /api/v1/categories/roots`: Retrieve top-level root categories.
- `GET /api/v1/categories/{id}/subcategories`: Retrieve immediate children.

#### 5.3 Department Management (`/api/v1/departments`)
- `POST /api/v1/departments`: Create department with cost center and budget.
- `GET /api/v1/departments`: Paginated search.
- `GET /api/v1/departments/active`: Dropdown-friendly list of active departments.

#### 5.4 Approval Hierarchies (`/api/v1/approval-hierarchies`)
- `POST /api/v1/approval-hierarchies`: Create approval tier with threshold limits.
- `GET /api/v1/approval-hierarchies/resolve?amount=250000&departmentId=1&categoryId=1`: Dynamically resolve approvers for a given amount.

#### 5.5 Supplier Performance (`/api/v1/suppliers/{id}/performance`)
- `POST /api/v1/suppliers/{id}/performance`: Record evaluation (Quality, Delivery, Responsiveness 0-100).
- `GET /api/v1/suppliers/{id}/performance/summary`: Scorecard with weighted average and letter grade (`A`, `B`, `C`, `D`).

#### 5.6 Supplier Compliance (`/api/v1/suppliers/{id}/compliance`)
- `POST /api/v1/suppliers/{id}/compliance`: Register certificate (ISO, TAX, INSURANCE, etc.).
- `GET /api/v1/suppliers/compliance/expiring?daysThreshold=30`: Compliance alert query.
- `PATCH /api/v1/suppliers/compliance/{id}/verify`: Mark certificate verified.

#### 5.7 Purchase Requisitions & Workflow Automation (`/api/v1/requisitions`)
- `POST /api/v1/requisitions`: Create new purchase requisition in `DRAFT` status with line items.
- `GET /api/v1/requisitions`: Search and filter requisitions by status, department, supplier, or keyword.
- `GET /api/v1/requisitions/{id}`: View full requisition details, line items, and approval steps.
- `GET /api/v1/requisitions/number/{requisitionNumber}`: View requisition by unique code (`PR-2026-XXXXX`).
- `PUT /api/v1/requisitions/{id}`: Modify requisition (allowed only in `DRAFT` or `REVISION_REQUIRED`).
- `POST /api/v1/requisitions/{id}/submit`: Submit into automated routing engine (generates multi-level approval steps or flags compliance exceptions).
- `POST /api/v1/requisitions/{id}/approval`: Approver action (`APPROVE`, `REJECT`, `REQUEST_REVISION`) on current active tier.
- `POST /api/v1/requisitions/{id}/cancel`: Cancel requisition before completion.
- `POST /api/v1/requisitions/{id}/resolve-compliance`: Clear compliance exception flag to resume approval routing.
- `GET /api/v1/requisitions/{id}/workflow-progress`: Real-time workflow tracker (progress %, current pending tier/approver, timeline).
- `GET /api/v1/requisitions/pending-approvals?approverEmail=...`: Approver dashboard inbox.
- `GET /api/v1/requisitions/ready-for-po`: Retrieve `APPROVED` requisitions ready for Module 3 Purchase Order conversion.
- `POST /api/v1/requisitions/{id}/mark-po-converted?poNumber=...`: Handoff hook connecting Module 2 requisitions to Module 3 purchase orders.

#### 5.8 Purchase Order Management & Fulfillment Tracking (`/api/v1/purchase-orders`)
- `POST /api/v1/purchase-orders/generate-from-requisition`: Generate purchase order from an approved requisition (auto-calculates subtotal, 18% GST/tax, shipping, discounts).
- `POST /api/v1/purchase-orders`: Create manual purchase order directly.
- `GET /api/v1/purchase-orders`: Search and list purchase orders with filters (status, supplier, department, search term).
- `GET /api/v1/purchase-orders/{id}`: Retrieve detailed purchase order with financial breakdown, line items, and fulfillment rates.
- `GET /api/v1/purchase-orders/number/{orderNumber}`: Retrieve purchase order by order number (`PO-YYYY-XXXXX`).
- `PATCH /api/v1/purchase-orders/{id}/issue`: Issue PO to vendor (`DRAFT` → `ISSUED`).
- `PATCH /api/v1/purchase-orders/{id}/confirm`: Vendor acknowledges and confirms delivery commitment (`ISSUED` → `CONFIRMED`).
- `POST /api/v1/purchase-orders/{id}/goods-receipts`: Record Goods Receipt Note (GRN) for partial or full delivery with carrier tracking and inspection.
- `GET /api/v1/purchase-orders/{id}/goods-receipts`: Retrieve all Goods Receipt Notes for an order.
- `PATCH /api/v1/purchase-orders/{id}/cancel`: Cancel purchase order before fulfillment.
- `PATCH /api/v1/purchase-orders/{id}/close`: Conclude and close a fully delivered purchase order (`DELIVERED` → `CLOSED`).
- `GET /api/v1/purchase-orders/{id}/fulfillment-summary`: Real-time fulfillment tracking (ordered vs. received units, remaining balance, overdue alerts, delivery status message).
- `GET /api/v1/purchase-orders/metrics`: Enterprise-wide procurement status & spend visibility (total spend, active orders count, orders by status, average fulfillment rate).

### 6. VirtualBot FAQ Assistant

The authenticated Procflow dashboard includes a local FAQ assistant for requisition creation, approval workflows, purchase-order fulfillment, goods receipts, and master data. It uses simple in-browser intent matching; no question is sent to an external AI service or persisted. The assistant cannot look up personal records, perform procurement actions, or connect to a live agent. A support escalation destination is not configured.

