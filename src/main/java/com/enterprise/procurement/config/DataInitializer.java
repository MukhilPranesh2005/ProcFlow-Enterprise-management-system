package com.enterprise.procurement.config;

import com.enterprise.procurement.approval.ApprovalHierarchy;
import com.enterprise.procurement.approval.ApprovalHierarchyRepository;
import com.enterprise.procurement.category.Category;
import com.enterprise.procurement.category.CategoryRepository;
import com.enterprise.procurement.compliance.ComplianceStatus;
import com.enterprise.procurement.compliance.ComplianceType;
import com.enterprise.procurement.compliance.SupplierComplianceRecord;
import com.enterprise.procurement.compliance.SupplierComplianceRepository;
import com.enterprise.procurement.department.Department;
import com.enterprise.procurement.department.DepartmentRepository;
import com.enterprise.procurement.performance.SupplierPerformanceRecord;
import com.enterprise.procurement.performance.SupplierPerformanceRepository;
import com.enterprise.procurement.supplier.RiskTier;
import com.enterprise.procurement.supplier.Supplier;
import com.enterprise.procurement.supplier.SupplierRepository;
import com.enterprise.procurement.supplier.SupplierStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Initializes realistic master seed data on application startup for demo and evaluation.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;
    private final ApprovalHierarchyRepository approvalRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierPerformanceRepository performanceRepository;
    private final SupplierComplianceRepository complianceRepository;
    private final com.enterprise.procurement.catalog.ProductRepository productRepository;
    private final com.enterprise.procurement.catalog.SupplierProductRepository supplierProductRepository;
    private final com.enterprise.procurement.requisition.RequisitionService requisitionService;
    private final com.enterprise.procurement.order.PurchaseOrderService orderService;

    @Override
    @Transactional
    public void run(String... args) {
        if (departmentRepository.count() > 0) {
            log.info("Master data already initialized. Skipping seed data generation.");
            return;
        }

        log.info("Initializing Master Seed Data for Module 1...");

        // 1. Departments
        Department deptIT = departmentRepository.save(Department.builder()
                .deptCode("DEP-IT")
                .name("Information Technology")
                .costCenterCode("CC-IT-101")
                .headOfDepartmentEmail("hod.it@enterprise.com")
                .budgetAllocation(new BigDecimal("15000000.00"))
                .active(true)
                .build());

        Department deptFin = departmentRepository.save(Department.builder()
                .deptCode("DEP-FIN")
                .name("Finance & Accounting")
                .costCenterCode("CC-FIN-201")
                .headOfDepartmentEmail("hod.finance@enterprise.com")
                .budgetAllocation(new BigDecimal("8000000.00"))
                .active(true)
                .build());

        Department deptOps = departmentRepository.save(Department.builder()
                .deptCode("DEP-OPS")
                .name("Supply Chain & Operations")
                .costCenterCode("CC-OPS-301")
                .headOfDepartmentEmail("hod.operations@enterprise.com")
                .budgetAllocation(new BigDecimal("25000000.00"))
                .active(true)
                .build());

        log.info("Seeded 3 departments.");

        // 2. Categories (with hierarchy)
        Category catHardware = categoryRepository.save(Category.builder()
                .categoryCode("CAT-HW")
                .name("IT Hardware & Infrastructure")
                .description("Physical computing infrastructure, servers, and devices")
                .spendingLimit(new BigDecimal("10000000.00"))
                .active(true)
                .build());

        Category catLaptops = categoryRepository.save(Category.builder()
                .categoryCode("CAT-HW-LAP")
                .name("Laptops & Workstations")
                .description("Developer laptops, monitors, and workstation peripherals")
                .parentCategory(catHardware)
                .spendingLimit(new BigDecimal("4000000.00"))
                .active(true)
                .build());

        Category catFacilities = categoryRepository.save(Category.builder()
                .categoryCode("CAT-FAC")
                .name("Facilities & Maintenance")
                .description("Building utilities, furnishings, and maintenance contracts")
                .spendingLimit(new BigDecimal("5000000.00"))
                .active(true)
                .build());

        log.info("Seeded 3 categories with hierarchy.");

        // 3. Approval Matrices & Auto-Approval Policies
        approvalRepository.save(ApprovalHierarchy.builder()
                .department(deptIT)
                .category(catHardware)
                .approvalTier(1)
                .approverRole("IT Team Lead")
                .approverEmail("lead.it@enterprise.com")
                .minThresholdAmount(new BigDecimal("0.00"))
                .maxThresholdAmount(new BigDecimal("50000.00"))
                .active(true)
                .autoApprovalAllowed(true)
                .maxAutoApprovalAmount(new BigDecimal("25000.00"))
                .requiresBudgetCheck(true)
                .requiresCategoryLimitCheck(true)
                .maxSupplierRiskTier(RiskTier.LOW)
                .allowSelfApproval(false)
                .build());

        approvalRepository.save(ApprovalHierarchy.builder()
                .department(deptIT)
                .category(catHardware)
                .approvalTier(2)
                .approverRole("IT Director")
                .approverEmail("director.it@enterprise.com")
                .minThresholdAmount(new BigDecimal("50000.01"))
                .maxThresholdAmount(new BigDecimal("500000.00"))
                .active(true)
                .autoApprovalAllowed(false)
                .requiresBudgetCheck(true)
                .requiresCategoryLimitCheck(true)
                .maxSupplierRiskTier(RiskTier.MEDIUM)
                .allowSelfApproval(false)
                .build());

        approvalRepository.save(ApprovalHierarchy.builder()
                .department(deptOps)
                .category(catFacilities)
                .approvalTier(1)
                .approverRole("Facilities & Operations Manager")
                .approverEmail("ops.manager@enterprise.com")
                .minThresholdAmount(new BigDecimal("0.00"))
                .maxThresholdAmount(new BigDecimal("50000.00"))
                .active(true)
                .autoApprovalAllowed(true)
                .maxAutoApprovalAmount(new BigDecimal("25000.00"))
                .requiresBudgetCheck(true)
                .requiresCategoryLimitCheck(true)
                .maxSupplierRiskTier(RiskTier.LOW)
                .allowSelfApproval(false)
                .build());

        approvalRepository.save(ApprovalHierarchy.builder()
                .department(null) // Global Tier 3
                .category(null)
                .approvalTier(3)
                .approverRole("Chief Financial Officer (CFO)")
                .approverEmail("cfo@enterprise.com")
                .minThresholdAmount(new BigDecimal("500000.01"))
                .maxThresholdAmount(null) // Unbounded
                .active(true)
                .autoApprovalAllowed(false)
                .requiresBudgetCheck(true)
                .requiresCategoryLimitCheck(true)
                .maxSupplierRiskTier(RiskTier.HIGH)
                .allowSelfApproval(false)
                .build());

        log.info("Seeded approval hierarchy tiers with policy configurations.");

        // 4. Suppliers
        Supplier supApex = supplierRepository.save(Supplier.builder()
                .supplierCode("SUP-00101")
                .legalName("Apex Systems & Technologies Pvt Ltd")
                .tradeName("Apex Tech")
                .taxId("29AABCA1234F1Z9")
                .registrationNumber("U72200KA2018PTC112233")
                .email("contact@apextech.com")
                .phone("+91-80-45678900")
                .addressLine1("Plot 14, Phase 2, Electronic City")
                .city("Bengaluru")
                .state("Karnataka")
                .country("India")
                .postalCode("560100")
                .contactPersonName("Rajesh Sharma")
                .contactPersonPhone("+91-9876543210")
                .contactPersonEmail("rajesh.sharma@apextech.com")
                .bankAccountNumber("50200012345678")
                .bankName("HDFC Bank")
                .bankBranch("Electronic City")
                .bankSwiftBic("HDFCINBBXXX")
                .status(SupplierStatus.ACTIVE)
                .riskTier(RiskTier.LOW)
                .statusRemarks("Fully vetted and active enterprise vendor.")
                .deleted(false)
                .build());

        Supplier supCloud = supplierRepository.save(Supplier.builder()
                .supplierCode("SUP-00102")
                .legalName("CloudScale Infra Networks Inc")
                .tradeName("CloudScale")
                .taxId("27AAACN5678K1Z3")
                .registrationNumber("U74999MH2021FTC334455")
                .email("sales@cloudscale.io")
                .phone("+91-22-67890123")
                .addressLine1("Bandra-Kurla Complex, Tower 3")
                .city("Mumbai")
                .state("Maharashtra")
                .country("India")
                .postalCode("400051")
                .contactPersonName("Ananya Deshmukh")
                .contactPersonPhone("+91-9123456780")
                .contactPersonEmail("ananya.d@cloudscale.io")
                .bankAccountNumber("987654321012")
                .bankName("ICICI Bank")
                .bankBranch("BKC Mumbai")
                .bankSwiftBic("ICICINBBXXX")
                .status(SupplierStatus.PENDING_APPROVAL)
                .riskTier(RiskTier.MEDIUM)
                .statusRemarks("Registration submitted, awaiting compliance sign-off.")
                .deleted(false)
                .build());

        Supplier supDraft = supplierRepository.save(Supplier.builder()
                .supplierCode("SUP-00103")
                .legalName("Metro Office Solutions LLP")
                .tradeName("Metro Solutions")
                .taxId("07AABCM9012P1ZV")
                .registrationNumber("AAB-9012")
                .email("info@metrooffices.in")
                .phone("+91-11-23456789")
                .addressLine1("Connaught Place, Block B")
                .city("New Delhi")
                .state("Delhi")
                .country("India")
                .postalCode("110001")
                .status(SupplierStatus.DRAFT)
                .riskTier(RiskTier.LOW)
                .statusRemarks("Initial draft created by procurement clerk.")
                .deleted(false)
                .build());

        log.info("Seeded 3 suppliers across ACTIVE, PENDING_APPROVAL, and DRAFT statuses.");

        // 5. Performance Evaluations
        performanceRepository.save(SupplierPerformanceRecord.builder()
                .supplier(supApex)
                .evaluationDate(LocalDate.now().minusMonths(1))
                .qualityScore(new BigDecimal("95.00"))
                .deliveryPunctualityScore(new BigDecimal("92.00"))
                .responsivenessScore(new BigDecimal("90.00"))
                .overallRating(new BigDecimal("92.70")) // 95*0.4 + 92*0.35 + 90*0.25 = 38 + 32.2 + 22.5 = 92.7
                .remarks("High quality servers delivered ahead of schedule.")
                .evaluatedBy("Priya Nair (Procurement QA)")
                .build());

        performanceRepository.save(SupplierPerformanceRecord.builder()
                .supplier(supApex)
                .evaluationDate(LocalDate.now().minusMonths(3))
                .qualityScore(new BigDecimal("90.00"))
                .deliveryPunctualityScore(new BigDecimal("88.00"))
                .responsivenessScore(new BigDecimal("85.00"))
                .overallRating(new BigDecimal("88.05"))
                .remarks("Good response time and clear communication.")
                .evaluatedBy("Priya Nair (Procurement QA)")
                .build());

        log.info("Seeded performance evaluation records.");

        // 6. Compliance Records
        complianceRepository.save(SupplierComplianceRecord.builder()
                .supplier(supApex)
                .complianceType(ComplianceType.ISO_9001)
                .certificateNumber("CERT-ISO9001-2024-APEX")
                .issuingAuthority("TÜV SÜD South Asia")
                .validFrom(LocalDate.now().minusYears(1))
                .validUntil(LocalDate.now().plusYears(2))
                .status(ComplianceStatus.VALID)
                .verified(true)
                .verifiedBy("R. Venkat - Senior Compliance Officer")
                .documentUrl("https://compliance.enterprise.com/docs/apex-iso9001.pdf")
                .remarks("Valid certification verified in annual supplier audit.")
                .build());

        complianceRepository.save(SupplierComplianceRecord.builder()
                .supplier(supApex)
                .complianceType(ComplianceType.TAX_CLEARANCE)
                .certificateNumber("GST-CLEARANCE-Q2-2026")
                .issuingAuthority("Goods and Services Tax Network (GSTN)")
                .validFrom(LocalDate.now().minusMonths(3))
                .validUntil(LocalDate.now().plusDays(15)) // Expiring soon (<30 days)!
                .status(ComplianceStatus.EXPIRING_SOON)
                .verified(true)
                .verifiedBy("Finance Audit Team")
                .remarks("Tax clearance expiring soon; notice dispatched.")
                .build());

        log.info("Seeded compliance records (including an expiring certificate for alert testing).");

        // 6b. Central Product Catalog & Multi-Supplier Offerings
        log.info("Initializing Central Product Catalog & Multi-Supplier Offerings...");
        com.enterprise.procurement.catalog.Product prodLaptop = productRepository.save(com.enterprise.procurement.catalog.Product.builder()
                .productCode("PRD-1001")
                .name("MacBook Pro 16-inch M3 Max (64GB RAM, 1TB SSD)")
                .description("High-performance workstation laptop for senior software engineers and data scientists.")
                .category(catLaptops)
                .specifications("Apple M3 Max 16-core CPU, 40-core GPU, 64GB Unified Memory, 1TB SSD, Liquid Retina XDR display, Space Black.")
                .unitOfMeasure("UNITS")
                .active(true)
                .build());

        supplierProductRepository.save(com.enterprise.procurement.catalog.SupplierProduct.builder()
                .product(prodLaptop)
                .supplier(supApex) // ACTIVE, Rating 92.7 (Grade A)
                .unitPrice(new BigDecimal("345000.00"))
                .currency("INR")
                .minOrderQuantity(1)
                .availabilityStatus(com.enterprise.procurement.catalog.AvailabilityStatus.IN_STOCK)
                .availableStockQuantity(15)
                .estimatedLeadDays(3)
                .discountPercentage(new BigDecimal("2.00"))
                .estimatedShippingCost(new BigDecimal("500.00"))
                .taxRate(new BigDecimal("18.00"))
                .active(true)
                .build());

        supplierProductRepository.save(com.enterprise.procurement.catalog.SupplierProduct.builder()
                .product(prodLaptop)
                .supplier(supCloud) // PENDING_APPROVAL -> Ineligible
                .unitPrice(new BigDecimal("335000.00"))
                .currency("INR")
                .minOrderQuantity(1)
                .availabilityStatus(com.enterprise.procurement.catalog.AvailabilityStatus.IN_STOCK)
                .availableStockQuantity(5)
                .estimatedLeadDays(5)
                .discountPercentage(BigDecimal.ZERO)
                .estimatedShippingCost(BigDecimal.ZERO)
                .taxRate(new BigDecimal("18.00"))
                .active(true)
                .build());

        com.enterprise.procurement.catalog.Product prodMonitor = productRepository.save(com.enterprise.procurement.catalog.Product.builder()
                .productCode("PRD-1002")
                .name("Dell UltraSharp 32-inch 4K USB-C Hub Monitor (U3223QE)")
                .description("IPS Black technology, 4K resolution, 90W power delivery USB-C hub with RJ45 connectivity.")
                .category(catHardware)
                .specifications("3840 x 2160 at 60Hz, 2000:1 contrast ratio, 100% sRGB, 98% DCI-P3, HDR400, Height Adjustable Stand.")
                .unitOfMeasure("UNITS")
                .active(true)
                .build());

        supplierProductRepository.save(com.enterprise.procurement.catalog.SupplierProduct.builder()
                .product(prodMonitor)
                .supplier(supApex)
                .unitPrice(new BigDecimal("68000.00"))
                .currency("INR")
                .minOrderQuantity(1)
                .availabilityStatus(com.enterprise.procurement.catalog.AvailabilityStatus.IN_STOCK)
                .availableStockQuantity(25)
                .estimatedLeadDays(2)
                .discountPercentage(new BigDecimal("5.00"))
                .estimatedShippingCost(new BigDecimal("300.00"))
                .taxRate(new BigDecimal("18.00"))
                .active(true)
                .build());

        supplierProductRepository.save(com.enterprise.procurement.catalog.SupplierProduct.builder()
                .product(prodMonitor)
                .supplier(supDraft) // DRAFT -> Ineligible
                .unitPrice(new BigDecimal("64000.00"))
                .currency("INR")
                .minOrderQuantity(1)
                .availabilityStatus(com.enterprise.procurement.catalog.AvailabilityStatus.LOW_STOCK)
                .availableStockQuantity(2)
                .estimatedLeadDays(8)
                .discountPercentage(BigDecimal.ZERO)
                .estimatedShippingCost(BigDecimal.ZERO)
                .taxRate(new BigDecimal("18.00"))
                .active(true)
                .build());

        com.enterprise.procurement.catalog.Product prodSwitch = productRepository.save(com.enterprise.procurement.catalog.Product.builder()
                .productCode("PRD-1003")
                .name("Cisco Catalyst 48-Port Gigabit PoE+ Enterprise Switch (C9300-48P)")
                .description("Stackable enterprise-class switch for high-density corporate data center and branch distribution.")
                .category(catHardware)
                .specifications("48 x 10/100/1000 Ethernet PoE+ ports, 437W PoE budget, Layer 3 routing, Cisco DNA Advantage.")
                .unitOfMeasure("UNITS")
                .active(true)
                .build());

        supplierProductRepository.save(com.enterprise.procurement.catalog.SupplierProduct.builder()
                .product(prodSwitch)
                .supplier(supApex)
                .unitPrice(new BigDecimal("185000.00"))
                .currency("INR")
                .minOrderQuantity(1)
                .availabilityStatus(com.enterprise.procurement.catalog.AvailabilityStatus.IN_STOCK)
                .availableStockQuantity(6)
                .estimatedLeadDays(4)
                .discountPercentage(BigDecimal.ZERO)
                .estimatedShippingCost(new BigDecimal("1200.00"))
                .taxRate(new BigDecimal("18.00"))
                .active(true)
                .build());

        com.enterprise.procurement.catalog.Product prodChair = productRepository.save(com.enterprise.procurement.catalog.Product.builder()
                .productCode("PRD-1004")
                .name("Ergonomic High-Back Executive Mesh Office Chair")
                .description("Ergonomic workstation chair with dynamic lumbar support and 4D adjustable armrests.")
                .category(catFacilities)
                .specifications("Breathable Korean mesh, class 4 gas lift, synchronized tilt mechanism, weight capacity 150kg.")
                .unitOfMeasure("UNITS")
                .active(true)
                .build());

        supplierProductRepository.save(com.enterprise.procurement.catalog.SupplierProduct.builder()
                .product(prodChair)
                .supplier(supApex)
                .unitPrice(new BigDecimal("22500.00"))
                .currency("INR")
                .minOrderQuantity(2) // Requires at least 2
                .availabilityStatus(com.enterprise.procurement.catalog.AvailabilityStatus.IN_STOCK)
                .availableStockQuantity(40)
                .estimatedLeadDays(3)
                .discountPercentage(new BigDecimal("10.00"))
                .estimatedShippingCost(new BigDecimal("600.00"))
                .taxRate(new BigDecimal("18.00"))
                .active(true)
                .build());

        log.info("Seeded 4 catalog products with multi-supplier offerings.");

        // 7. Module 2: Sample Purchase Requisitions & Approval Workflows
        log.info("Initializing Module 2: Sample Requisitions & Workflow Engine Data...");

        // Requisition 1: DRAFT requisition for IT Laptops
        com.enterprise.procurement.requisition.dto.PurchaseRequisitionResponse reqDraft = requisitionService.createRequisition(
                com.enterprise.procurement.requisition.dto.PurchaseRequisitionRequest.builder()
                        .title("Q4 Developer Laptops Refresh")
                        .description("Procurement of 10 high-performance developer laptops for new engineering hires.")
                        .departmentId(deptIT.getId())
                        .categoryId(catLaptops.getId())
                        .supplierId(supApex.getId())
                        .requesterName("Aarav Mehta")
                        .requesterEmail("aarav.mehta@enterprise.com")
                        .priority(com.enterprise.procurement.requisition.RequisitionPriority.HIGH)
                        .items(List.of(
                                com.enterprise.procurement.requisition.dto.RequisitionItemRequest.builder()
                                        .itemDescription("Developer Laptop (64GB RAM, 2TB SSD, M3 Max)")
                                        .quantity(10)
                                        .unitPrice(new BigDecimal("350000.00"))
                                        .unitOfMeasure("UNITS")
                                        .specifications("MacBook Pro 16-inch Space Black with AppleCare Enterprise")
                                        .requiredByDate(LocalDate.now().plusMonths(1))
                                        .build()
                        ))
                        .build()
        );
        log.info("Seeded Draft Requisition: {}", reqDraft.getRequisitionNumber());

        // Requisition 2: SUBMITTED -> PENDING_APPROVAL requisition routed through Tier 1
        com.enterprise.procurement.requisition.dto.PurchaseRequisitionResponse reqPending = requisitionService.createRequisition(
                com.enterprise.procurement.requisition.dto.PurchaseRequisitionRequest.builder()
                        .title("Network Switch & Rack Peripherals")
                        .description("Upgrading rack switches in data center rack 4.")
                        .departmentId(deptIT.getId())
                        .categoryId(catHardware.getId())
                        .supplierId(supApex.getId())
                        .requesterName("Kavita Rao")
                        .requesterEmail("kavita.rao@enterprise.com")
                        .priority(com.enterprise.procurement.requisition.RequisitionPriority.MEDIUM)
                        .items(List.of(
                                com.enterprise.procurement.requisition.dto.RequisitionItemRequest.builder()
                                        .itemDescription("48-Port Gigabit PoE Managed Switch")
                                        .quantity(2)
                                        .unitPrice(new BigDecimal("22000.00")) // 44,000 -> fits Tier 1 (0 to 50k)
                                        .unitOfMeasure("UNITS")
                                        .build()
                        ))
                        .build()
        );
        requisitionService.submitRequisition(reqPending.getId(), "kavita.rao@enterprise.com");
        log.info("Seeded Pending Approval Requisition: {} (Awaiting IT Team Lead)", reqPending.getRequisitionNumber());

        // Requisition 3: Converted to PO in Module 3
        com.enterprise.procurement.requisition.dto.PurchaseRequisitionResponse reqForOrder = requisitionService.createRequisition(
                com.enterprise.procurement.requisition.dto.PurchaseRequisitionRequest.builder()
                        .title("Facilities Air Filter Replacement")
                        .description("Quarterly HVAC air filter replacement supplies.")
                        .departmentId(deptOps.getId())
                        .categoryId(catFacilities.getId())
                        .supplierId(supApex.getId())
                        .requesterName("Suresh Menon")
                        .requesterEmail("suresh.m@enterprise.com")
                        .priority(com.enterprise.procurement.requisition.RequisitionPriority.LOW)
                        .items(List.of(
                                com.enterprise.procurement.requisition.dto.RequisitionItemRequest.builder()
                                        .itemDescription("Industrial HEPA Filter Pack")
                                        .quantity(5)
                                        .unitPrice(new BigDecimal("3000.00"))
                                        .unitOfMeasure("BOXES")
                                        .build()
                        ))
                        .build()
        );
        requisitionService.submitRequisition(reqForOrder.getId(), "suresh.m@enterprise.com");

        // Requisition 4: Stays APPROVED and ready for PO generation / testing
        com.enterprise.procurement.requisition.dto.PurchaseRequisitionResponse reqReadyForPo = requisitionService.createRequisition(
                com.enterprise.procurement.requisition.dto.PurchaseRequisitionRequest.builder()
                        .title("Operations Safety Helmets & Vests")
                        .description("Personal protective equipment for warehouse personnel.")
                        .departmentId(deptOps.getId())
                        .categoryId(catFacilities.getId())
                        .supplierId(supApex.getId())
                        .requesterName("Suresh Menon")
                        .requesterEmail("suresh.m@enterprise.com")
                        .priority(com.enterprise.procurement.requisition.RequisitionPriority.MEDIUM)
                        .items(List.of(
                                com.enterprise.procurement.requisition.dto.RequisitionItemRequest.builder()
                                        .itemDescription("Safety Helmet with Visor")
                                        .quantity(20)
                                        .unitPrice(new BigDecimal("1200.00"))
                                        .unitOfMeasure("UNITS")
                                        .build()
                        ))
                        .build()
        );
        requisitionService.submitRequisition(reqReadyForPo.getId(), "suresh.m@enterprise.com");
        log.info("Seeded Approved Requisition ready for PO conversion: {}", reqReadyForPo.getRequisitionNumber());

        // 8. Module 3: Purchase Order Generation & Goods Receipt Fulfillment
        log.info("Initializing Module 3: Purchase Order Management Seed Data...");

        // Generate PO from reqForOrder
        com.enterprise.procurement.order.dto.PurchaseOrderResponse poFacilities = orderService.generatePoFromRequisition(
                com.enterprise.procurement.order.dto.GeneratePoFromRequisitionRequest.builder()
                        .requisitionId(reqForOrder.getId())
                        .expectedDeliveryDate(LocalDate.now().plusWeeks(2))
                        .deliveryAddress("Building 4 Receiving Dock, North Campus")
                        .billingAddress("Accounts Payable, Corp HQ")
                        .paymentTerms("Net 30 Days")
                        .notes("Deliver between 9 AM and 4 PM weekdays only.")
                        .build(),
                "suresh.m@enterprise.com"
        );
        log.info("Seeded Generated PO from Requisition: {}", poFacilities.getOrderNumber());

        // Issue PO to vendor
        orderService.issuePurchaseOrder(poFacilities.getId(), "procurement.lead@enterprise.com");
        log.info("Issued PO {} to vendor {}", poFacilities.getOrderNumber(), poFacilities.getSupplierName());

        // Vendor confirms order
        orderService.confirmPurchaseOrder(poFacilities.getId(), "sales@apextech.com", LocalDate.now().plusWeeks(2));
        log.info("Vendor confirmed PO {}", poFacilities.getOrderNumber());

        // Record partial fulfillment (3 of 5 boxes received)
        Long firstItemId = poFacilities.getItems().get(0).getId();
        orderService.recordGoodsReceipt(
                poFacilities.getId(),
                com.enterprise.procurement.order.dto.GoodsReceiptRequest.builder()
                        .deliveryNoteNumber("DN-APEX-8841")
                        .carrierName("BlueDart Express")
                        .trackingWaybill("BD-99881122")
                        .receivedDate(LocalDate.now())
                        .receivedBy("Manoj Tiwari (Warehouse Supervisor)")
                        .inspectionRemarks("Batch 1 received in good condition. 3 boxes verified.")
                        .items(List.of(
                                com.enterprise.procurement.order.dto.GoodsReceiptItemRequest.builder()
                                        .orderItemId(firstItemId)
                                        .quantityReceived(3)
                                        .quantityRejected(0)
                                        .remarks("Initial shipment accepted.")
                                        .build()
                        ))
                        .build()
        );
        log.info("Recorded Goods Receipt for PO {} (Fulfillment now 60%)", poFacilities.getOrderNumber());

        log.info("All Modules 1, 2, and 3 Initialized Successfully!");
    }
}
