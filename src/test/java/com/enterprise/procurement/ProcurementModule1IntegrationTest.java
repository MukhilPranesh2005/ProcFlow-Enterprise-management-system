package com.enterprise.procurement;

import com.enterprise.procurement.approval.ApprovalHierarchyRequest;
import com.enterprise.procurement.category.CategoryRequest;
import com.enterprise.procurement.compliance.ComplianceRecordRequest;
import com.enterprise.procurement.compliance.ComplianceType;
import com.enterprise.procurement.department.DepartmentRequest;
import com.enterprise.procurement.performance.PerformanceRecordRequest;
import com.enterprise.procurement.supplier.RiskTier;
import com.enterprise.procurement.supplier.SupplierRequest;
import com.enterprise.procurement.supplier.SupplierStatus;
import com.enterprise.procurement.supplier.SupplierStatusUpdateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
public class ProcurementModule1IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should successfully retrieve seeded suppliers")
    void testGetSeededSuppliers() throws Exception {
        mockMvc.perform(get("/api/v1/suppliers")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.data.content[0].supplierCode").exists());
    }

    @Test
    @DisplayName("Should create new supplier and return 201 Created with auto-generated code")
    void testCreateSupplierSuccess() throws Exception {
        SupplierRequest request = SupplierRequest.builder()
                .legalName("TechGlobal Innovations Private Ltd")
                .tradeName("TechGlobal")
                .taxId("33AABCT9988Z1ZP")
                .email("info@techglobal.com")
                .phone("+91-44-22334455")
                .city("Chennai")
                .state("Tamil Nadu")
                .country("India")
                .riskTier(RiskTier.LOW)
                .build();

        mockMvc.perform(post("/api/v1/suppliers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.supplierCode", startsWith("SUP-")))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.legalName").value("TechGlobal Innovations Private Ltd"));
    }

    @Test
    @DisplayName("Should reject supplier creation with duplicate taxId (409 Conflict)")
    void testCreateSupplierDuplicateTaxId() throws Exception {
        SupplierRequest request = SupplierRequest.builder()
                .legalName("Duplicate Vendor")
                .taxId("29AABCA1234F1Z9") // Already seeded for Apex
                .email("dup@vendor.com")
                .phone("+91-80-12345678")
                .riskTier(RiskTier.HIGH)
                .build();

        mockMvc.perform(post("/api/v1/suppliers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    @DisplayName("Should reject supplier creation when required fields are missing (400 Bad Request)")
    void testCreateSupplierValidationFailure() throws Exception {
        SupplierRequest invalidRequest = SupplierRequest.builder()
                .legalName("") // Blank legal name
                .taxId("")
                .email("not-an-email") // Invalid email format
                .phone("")
                .build();

        mockMvc.perform(post("/api/v1/suppliers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.validationErrors.legalName").exists())
                .andExpect(jsonPath("$.validationErrors.taxId").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists());
    }

    @Test
    @DisplayName("Should transition supplier status DRAFT -> PENDING_APPROVAL")
    void testTransitionSupplierStatus() throws Exception {
        // Create supplier
        SupplierRequest request = SupplierRequest.builder()
                .legalName("Status Test Supplier Ltd")
                .taxId("19AABCS5544L1Z1")
                .email("status@test.com")
                .phone("+91-33-44556677")
                .riskTier(RiskTier.MEDIUM)
                .build();

        String res = mockMvc.perform(post("/api/v1/suppliers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(res).path("data").path("id").asLong();

        // Transition to PENDING_APPROVAL
        SupplierStatusUpdateRequest statusUpdate = SupplierStatusUpdateRequest.builder()
                .targetStatus(SupplierStatus.PENDING_APPROVAL)
                .remarks("Documents submitted for verification")
                .build();

        mockMvc.perform(patch("/api/v1/suppliers/" + id + "/status").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"));
    }

    @Test
    @DisplayName("Should create category and subcategory hierarchy")
    void testCreateCategoryHierarchy() throws Exception {
        CategoryRequest rootReq = CategoryRequest.builder()
                .categoryCode("CAT-HR-TEST")
                .name("HR & Training")
                .spendingLimit(new BigDecimal("2000000.00"))
                .build();

        String rootRes = mockMvc.perform(post("/api/v1/categories").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rootReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long rootId = objectMapper.readTree(rootRes).path("data").path("id").asLong();

        CategoryRequest subReq = CategoryRequest.builder()
                .categoryCode("CAT-HR-TRAIN")
                .name("Technical Training Subscriptions")
                .parentCategoryId(rootId)
                .spendingLimit(new BigDecimal("500000.00"))
                .build();

        mockMvc.perform(post("/api/v1/categories").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(subReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.parentCategoryId").value(rootId));
    }

    @Test
    @DisplayName("Should create and retrieve department")
    void testDepartmentLifecycle() throws Exception {
        DepartmentRequest deptReq = DepartmentRequest.builder()
                .deptCode("DEP-LEGAL")
                .name("Legal & Corporate Governance")
                .costCenterCode("CC-LEG-401")
                .headOfDepartmentEmail("hod.legal@enterprise.com")
                .budgetAllocation(new BigDecimal("3000000.00"))
                .build();

        mockMvc.perform(post("/api/v1/departments").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deptReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.deptCode").value("DEP-LEGAL"));

        mockMvc.perform(get("/api/v1/departments/code/DEP-LEGAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Legal & Corporate Governance"));
    }

    @Test
    @DisplayName("Should resolve dynamic approval chain for given amount")
    void testResolveApprovalChain() throws Exception {
        mockMvc.perform(get("/api/v1/approval-hierarchies/resolve")
                        .param("departmentId", "1")
                        .param("categoryId", "1")
                        .param("amount", "25000.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].approverRole").value("IT Team Lead"));
    }

    @Test
    @DisplayName("Should record performance evaluation and calculate weighted overall rating")
    void testRecordPerformanceEvaluation() throws Exception {
        PerformanceRecordRequest request = PerformanceRecordRequest.builder()
                .evaluationDate(LocalDate.now())
                .qualityScore(new BigDecimal("90.00"))
                .deliveryPunctualityScore(new BigDecimal("80.00"))
                .responsivenessScore(new BigDecimal("100.00"))
                .evaluatedBy("Quality Inspector")
                .remarks("Solid vendor delivery")
                .build();

        // Apex has ID 1
        mockMvc.perform(post("/api/v1/suppliers/1/performance").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.overallRating").value(89.00)); // 90*0.4 + 80*0.35 + 100*0.25 = 36 + 28 + 25 = 89.00
    }

    @Test
    @DisplayName("Should register compliance certificate and check expiring alerts")
    void testComplianceRegistrationAndExpiringAlert() throws Exception {
        ComplianceRecordRequest request = ComplianceRecordRequest.builder()
                .complianceType(ComplianceType.ISO_27001)
                .certificateNumber("CERT-ISO27001-2026-TEST")
                .issuingAuthority("BSI Group")
                .validFrom(LocalDate.now().minusMonths(6))
                .validUntil(LocalDate.now().plusDays(20)) // Expiring within 30 days
                .verified(true)
                .build();

        mockMvc.perform(post("/api/v1/suppliers/1/compliance").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("EXPIRING_SOON"));

        mockMvc.perform(get("/api/v1/suppliers/compliance/expiring")
                        .param("daysThreshold", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))));
    }
}
