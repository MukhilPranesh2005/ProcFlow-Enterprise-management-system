package com.enterprise.procurement;

import com.enterprise.procurement.approval.ApprovalHierarchyRequest;
import com.enterprise.procurement.requisition.RequisitionPriority;
import com.enterprise.procurement.requisition.RequisitionStatus;
import com.enterprise.procurement.requisition.StepStatus;
import com.enterprise.procurement.requisition.dto.ApprovalActionRequest;
import com.enterprise.procurement.requisition.dto.PurchaseRequisitionRequest;
import com.enterprise.procurement.requisition.dto.RequisitionItemRequest;
import com.enterprise.procurement.supplier.RiskTier;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
public class ProcurementApprovalAutomationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Scenario A: Eligible routine purchase is automatically approved when policy permits")
    void testEligibleRoutinePurchaseAutoApproval() throws Exception {
        // Amount: 2 x 10,000 = 20,000 <= 25,000 maxAutoApproval threshold for Tier 1
        // Supplier: supApex (ACTIVE, LOW risk)
        PurchaseRequisitionRequest request = PurchaseRequisitionRequest.builder()
                .title("Routine Developer Keyboards & Mice")
                .description("Replacement mechanical keyboards for dev floor")
                .departmentId(1L) // IT Department
                .categoryId(1L)   // Hardware
                .supplierId(1L)   // supApex
                .requesterName("Siddharth Verma")
                .requesterEmail("siddharth.v@enterprise.com")
                .priority(RequisitionPriority.LOW)
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("Ergonomic Keyboard Bundle")
                                .quantity(2)
                                .unitPrice(new BigDecimal("10000.00"))
                                .unitOfMeasure("UNITS")
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit the requisition -> Should trigger policy-based AUTO_APPROVED!
        MvcResult submitResult = mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.approvalDate").exists())
                .andReturn();

        JsonNode submitJson = objectMapper.readTree(submitResult.getResponse().getContentAsString());
        assertEquals("APPROVED", submitJson.path("data").path("status").asText());

        // Verify audit log explicitly captures AUTO_APPROVED with policy details
        JsonNode auditLogs = submitJson.path("data").path("auditLogs");
        boolean autoApprovedLogFound = false;
        for (JsonNode a : auditLogs) {
            if ("AUTO_APPROVED".equals(a.path("action").asText())) {
                autoApprovedLogFound = true;
                assertTrue(a.path("details").asText().contains("Policy-based automatic approval granted"));
            }
        }
        assertTrue(autoApprovedLogFound, "Audit log must contain AUTO_APPROVED action");
    }

    @Test
    @DisplayName("Scenario B: Purchase above auto-approval threshold routes via hierarchy to human approvers")
    void testPurchaseAboveAutoApprovalThresholdRoutesToHuman() throws Exception {
        // Amount: 35,000 > 25,000 auto-approval threshold, but within Tier 1 limit (50,000)
        PurchaseRequisitionRequest request = PurchaseRequisitionRequest.builder()
                .title("Conference Room Smart Display")
                .description("4K display for meeting room 3B")
                .departmentId(1L)
                .categoryId(1L)
                .supplierId(1L)
                .requesterName("Anil Kapur")
                .requesterEmail("anil.k@enterprise.com")
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("55-inch Commercial Display")
                                .quantity(1)
                                .unitPrice(new BigDecimal("35000.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit -> Must NOT auto-approve; should be PENDING_APPROVAL for IT Team Lead
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.data.currentApprovalTier").value(1))
                .andExpect(jsonPath("$.data.approvalSteps", hasSize(1)))
                .andExpect(jsonPath("$.data.approvalSteps[0].approverEmail").value("lead.it@enterprise.com"));
    }

    @Test
    @DisplayName("Scenario C: Budget violation prevents auto-approval and routes to human review")
    void testBudgetViolationBypassesAutoApproval() throws Exception {
        // Create a department with a tiny budget of 15,000
        MvcResult deptResult = mockMvc.perform(post("/api/v1/departments").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deptCode\":\"DEP-MICRO\",\"name\":\"Micro R&D Unit\",\"costCenterCode\":\"CC-MIC-01\",\"headOfDepartmentEmail\":\"micro@enterprise.com\",\"budgetAllocation\":15000.00,\"active\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        long deptId = objectMapper.readTree(deptResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Configure Tier 1 rule for this department: 0-50,000 with autoApprovalAllowed=true up to 25,000 and budgetCheck=true
        ApprovalHierarchyRequest ruleReq = ApprovalHierarchyRequest.builder()
                .departmentId(deptId)
                .approvalTier(1)
                .approverRole("Micro Unit Lead")
                .approverEmail("micro.lead@enterprise.com")
                .minThresholdAmount(BigDecimal.ZERO)
                .maxThresholdAmount(new BigDecimal("50000.00"))
                .autoApprovalAllowed(true)
                .maxAutoApprovalAmount(new BigDecimal("25000.00"))
                .requiresBudgetCheck(true)
                .maxSupplierRiskTier(RiskTier.LOW)
                .build();

        mockMvc.perform(post("/api/v1/approval-hierarchies").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ruleReq)))
                .andExpect(status().isCreated());

        // Requisition amount: 20,000 (which is <= 25,000 maxAutoApproval, but > 15,000 department budget!)
        PurchaseRequisitionRequest req = PurchaseRequisitionRequest.builder()
                .title("Lab Measurement Probes")
                .departmentId(deptId)
                .categoryId(1L)
                .supplierId(1L)
                .requesterName("Lab Tech")
                .requesterEmail("lab.tech@enterprise.com")
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("Oscilloscope Probes")
                                .quantity(1)
                                .unitPrice(new BigDecimal("20000.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit -> Auto-approval must be bypassed due to budget violation and routed to human!
        MvcResult submitResult = mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"))
                .andReturn();

        JsonNode submitJson = objectMapper.readTree(submitResult.getResponse().getContentAsString());
        assertEquals("PENDING_APPROVAL", submitJson.path("data").path("status").asText());
    }

    @Test
    @DisplayName("Scenario D: Supplier compliance hold is preserved and cannot be bypassed")
    void testComplianceHoldPreservedOverAutoApproval() throws Exception {
        // Amount: 10,000 <= 25,000 auto-approval cap
        // Supplier: supDraft (ID 3, DRAFT status)
        PurchaseRequisitionRequest req = PurchaseRequisitionRequest.builder()
                .title("Low-Value Office Stationery from Draft Supplier")
                .departmentId(1L)
                .categoryId(1L)
                .supplierId(3L) // supDraft (DRAFT status)
                .requesterName("Clerk")
                .requesterEmail("clerk@enterprise.com")
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("Desk organizers")
                                .quantity(5)
                                .unitPrice(new BigDecimal("2000.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit must enter FLAGGED_FOR_COMPLIANCE
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FLAGGED_FOR_COMPLIANCE"));
    }

    @Test
    @DisplayName("Scenario F: Missing approval rule fails safely with clear exception")
    void testMissingApprovalRuleFailsSafely() throws Exception {
        // Create an isolated department with NO approval rules
        MvcResult deptResult = mockMvc.perform(post("/api/v1/departments").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deptCode\":\"DEP-ORPHAN\",\"name\":\"Unconfigured Department\",\"costCenterCode\":\"CC-ORP-01\",\"headOfDepartmentEmail\":\"orphan@enterprise.com\",\"active\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        long orphanDeptId = objectMapper.readTree(deptResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Create requisition for an unconfigured department with amount = 25,000 (no rule 0-500k exists for orphan dept)
        PurchaseRequisitionRequest req = PurchaseRequisitionRequest.builder()
                .title("Mid-Value Purchase with no rule")
                .departmentId(orphanDeptId)
                .categoryId(3L) // Facilities
                .requesterName("Tester")
                .requesterEmail("tester@enterprise.com")
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("Custom Department Furniture")
                                .quantity(1)
                                .unitPrice(new BigDecimal("25000.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit -> Must fail safely (422 Unprocessable Entity) rather than auto-approving!
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("No applicable approval hierarchy rule configured")));
    }

    @Test
    @DisplayName("Self-Approval Defense: Requesters are blocked from approving their own purchase requests")
    void testRequesterSelfApprovalDefense() throws Exception {
        // Requester email matches approver email
        PurchaseRequisitionRequest req = PurchaseRequisitionRequest.builder()
                .title("IT Team Lead Self-Requested Hardware")
                .departmentId(1L)
                .categoryId(1L)
                .supplierId(1L)
                .requesterName("IT Team Lead")
                .requesterEmail("lead.it@enterprise.com") // Same as Tier 1 approver!
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("USB-C Docking Stations")
                                .quantity(2)
                                .unitPrice(new BigDecimal("18000.00")) // Total 36,000 -> Routes to Tier 1
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit -> Enters PENDING_APPROVAL for lead.it@enterprise.com
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"));

        // IT Team Lead attempts to approve their own requisition -> Must be rejected!
        ApprovalActionRequest selfApproval = ApprovalActionRequest.builder()
                .action(ApprovalActionRequest.ActionType.APPROVE)
                .approverEmail("lead.it@enterprise.com")
                .comments("Self approval attempt")
                .build();

        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/approval").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(selfApproval)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("not authorized to self-approve")));
    }

    @Test
    @DisplayName("Approval Automation Metrics Endpoint: Should accurately report efficiency rates")
    void testApprovalAutomationMetricsEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/requisitions/approval-automation-metrics")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalRequisitions").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalSubmittedRequisitions").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.automaticApprovalRate").isNumber())
                .andExpect(jsonPath("$.data.averageApprovalWaitingTimeFormatted").exists());
    }
}
