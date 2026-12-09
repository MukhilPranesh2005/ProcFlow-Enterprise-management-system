package com.enterprise.procurement;

import com.enterprise.procurement.requisition.RequisitionPriority;
import com.enterprise.procurement.requisition.RequisitionStatus;
import com.enterprise.procurement.requisition.StepStatus;
import com.enterprise.procurement.requisition.dto.ApprovalActionRequest;
import com.enterprise.procurement.requisition.dto.PurchaseRequisitionRequest;
import com.enterprise.procurement.requisition.dto.RequisitionItemRequest;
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
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
public class ProcurementModule2WorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should successfully list seeded requisitions across workflow stages")
    void testGetSeededRequisitions() throws Exception {
        mockMvc.perform(get("/api/v1/requisitions")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.data.content[0].requisitionNumber").value(startsWith("PR-")));
    }

    @Test
    @DisplayName("Should create draft purchase requisition with items and calculate subtotal correctly")
    void testCreateDraftRequisition() throws Exception {
        PurchaseRequisitionRequest request = PurchaseRequisitionRequest.builder()
                .title("Ergonomic Chairs & Desks")
                .description("Ergonomic office setup for facilities expansion")
                .departmentId(1L) // IT Department
                .categoryId(1L)   // Hardware & Infrastructure
                .requesterName("Rohit Verma")
                .requesterEmail("rohit.v@enterprise.com")
                .priority(RequisitionPriority.MEDIUM)
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("Adjustable Standing Desk")
                                .quantity(5)
                                .unitPrice(new BigDecimal("15000.00"))
                                .unitOfMeasure("UNITS")
                                .requiredByDate(LocalDate.now().plusMonths(1))
                                .build(),
                        RequisitionItemRequest.builder()
                                .itemDescription("Ergonomic Mesh Chair")
                                .quantity(5)
                                .unitPrice(new BigDecimal("8000.00"))
                                .unitOfMeasure("UNITS")
                                .requiredByDate(LocalDate.now().plusMonths(1))
                                .build()
                ))
                .build();

        // Total should be: (5 * 15000) + (5 * 8000) = 75000 + 40000 = 115000.00
        mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.requisitionNumber").value(startsWith("PR-")))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.totalEstimatedAmount").value(115000.0))
                .andExpect(jsonPath("$.data.items", hasSize(2)))
                .andExpect(jsonPath("$.data.auditLogs", hasSize(1)));
    }

    @Test
    @DisplayName("Should reject requisition creation if line items are empty")
    void testCreateRequisitionValidationFailure() throws Exception {
        PurchaseRequisitionRequest request = PurchaseRequisitionRequest.builder()
                .title("Invalid Empty Requisition")
                .departmentId(1L)
                .categoryId(1L)
                .requesterName("Tester")
                .requesterEmail("tester@enterprise.com")
                .items(List.of()) // Empty items
                .build();

        mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    @DisplayName("Should execute multi-tier sequential approval workflow from Tier 1 to Final Approval")
    void testMultiTierSequentialApprovalWorkflow() throws Exception {
        // 1. Create a requisition with amount = 120,000.
        // Tier 1 rule: 0 to 50,000 (IT Team Lead: lead.it@enterprise.com)
        // Tier 2 rule: 50,000.01 to 500,000 (IT Director: director.it@enterprise.com)
        // Chain will require Tier 2 (or both Tier 1 & 2 depending on thresholds)
        PurchaseRequisitionRequest request = PurchaseRequisitionRequest.builder()
                .title("Core Server Memory Upgrades")
                .description("RAM modules for virtualization host cluster")
                .departmentId(1L) // IT
                .categoryId(1L)   // Hardware
                .supplierId(1L)   // supApex (ACTIVE)
                .requesterName("Deepak Joshi")
                .requesterEmail("deepak.j@enterprise.com")
                .priority(RequisitionPriority.HIGH)
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("128GB DDR5 ECC Server RAM")
                                .quantity(4)
                                .unitPrice(new BigDecimal("20000.00")) // 80,000 -> requires Tier 2
                                .unitOfMeasure("UNITS")
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long reqId = createdJson.path("data").path("id").asLong();

        // 2. Submit the requisition
        MvcResult submitResult = mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf())
                        .param("submittedByEmail", "deepak.j@enterprise.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"))
                .andReturn();

        JsonNode submitJson = objectMapper.readTree(submitResult.getResponse().getContentAsString());
        JsonNode steps = submitJson.path("data").path("approvalSteps");
        int stepCount = steps.size();
        assertEquals(true, stepCount >= 1);

        String activeApproverEmail = steps.get(0).path("approverEmail").asText();

        // 3. Test Unauthorized approver cannot approve
        ApprovalActionRequest unauthorizedRequest = ApprovalActionRequest.builder()
                .action(ApprovalActionRequest.ActionType.APPROVE)
                .approverEmail("random.intruder@enterprise.com")
                .comments("Unauthorized attempt")
                .build();

        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/approval").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unauthorizedRequest)))
                .andExpect(status().isUnprocessableEntity());

        // 4. Authorized approver approves Step 1
        ApprovalActionRequest validApproval = ApprovalActionRequest.builder()
                .action(ApprovalActionRequest.ActionType.APPROVE)
                .approverEmail(activeApproverEmail)
                .comments("Approved - within departmental infrastructure budget.")
                .build();

        MvcResult approvalResult = mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/approval").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validApproval)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode afterStep1Json = objectMapper.readTree(approvalResult.getResponse().getContentAsString());
        String currentStatus = afterStep1Json.path("data").path("status").asText();

        // If another tier exists, approve it until APPROVED
        if ("PENDING_APPROVAL".equals(currentStatus)) {
            JsonNode remainingSteps = afterStep1Json.path("data").path("approvalSteps");
            for (JsonNode step : remainingSteps) {
                if ("PENDING".equals(step.path("stepStatus").asText())) {
                    String nextApprover = step.path("approverEmail").asText();
                    ApprovalActionRequest nextApproval = ApprovalActionRequest.builder()
                            .action(ApprovalActionRequest.ActionType.APPROVE)
                            .approverEmail(nextApprover)
                            .comments("Final tier sign-off granted.")
                            .build();

                    mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/approval").with(csrf())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(nextApproval)))
                            .andExpect(status().isOk());
                }
            }
        }

        // Verify final status is APPROVED
        mockMvc.perform(get("/api/v1/requisitions/" + reqId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.approvalDate").exists());

        // 5. Verify real-time progress monitor indicates 100% complete
        mockMvc.perform(get("/api/v1/requisitions/" + reqId + "/workflow-progress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progressPercentage").value(100.0))
                .andExpect(jsonPath("$.data.status").value("APPROVED"));
    }

    @Test
    @DisplayName("Should handle rejection workflow and skip remaining tiers")
    void testRejectionWorkflow() throws Exception {
        PurchaseRequisitionRequest request = PurchaseRequisitionRequest.builder()
                .title("Unnecessary Luxury Office Gadgets")
                .description("High end coffee makers")
                .departmentId(1L)
                .categoryId(1L)
                .requesterName("Vikas Khanna")
                .requesterEmail("vikas.k@enterprise.com")
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("Espresso Machine")
                                .quantity(1)
                                .unitPrice(new BigDecimal("35000.00")) // Tier 1: IT Team Lead (0-50k)
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk());

        // Reject by Tier 1 approver
        ApprovalActionRequest rejectAction = ApprovalActionRequest.builder()
                .action(ApprovalActionRequest.ActionType.REJECT)
                .approverEmail("lead.it@enterprise.com")
                .comments("Out of procurement scope for IT infrastructure budget.")
                .build();

        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/approval").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rejectAction)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.rejectionReason").value("Out of procurement scope for IT infrastructure budget."));
    }

    @Test
    @DisplayName("Should handle revision workflow allowing requester to edit and resubmit")
    void testRevisionWorkflow() throws Exception {
        PurchaseRequisitionRequest request = PurchaseRequisitionRequest.builder()
                .title("Monitors for QA Lab")
                .description("Initial monitor purchase request")
                .departmentId(1L)
                .categoryId(1L)
                .requesterName("Neha Sen")
                .requesterEmail("neha.s@enterprise.com")
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("24-inch Basic Monitor")
                                .quantity(2)
                                .unitPrice(new BigDecimal("15000.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk());

        // Approver requests revision
        ApprovalActionRequest revisionAction = ApprovalActionRequest.builder()
                .action(ApprovalActionRequest.ActionType.REQUEST_REVISION)
                .approverEmail("lead.it@enterprise.com")
                .comments("Please upgrade specification to 27-inch 4K with USB-C Hub.")
                .build();

        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/approval").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revisionAction)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVISION_REQUIRED"));

        // Requester updates requisition with requested specs
        request.setTitle("27-inch 4K Monitors for QA Lab");
        request.setItems(List.of(
                RequisitionItemRequest.builder()
                        .itemDescription("27-inch 4K USB-C Professional Monitor")
                        .quantity(2)
                        .unitPrice(new BigDecimal("22000.00"))
                        .build()
        ));

        mockMvc.perform(put("/api/v1/requisitions/" + reqId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEstimatedAmount").value(44000.0));

        // Resubmit
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"));
    }

    @Test
    @DisplayName("Should automatically flag requisition for compliance when supplier is not active")
    void testComplianceExceptionRouting() throws Exception {
        // Supplier 3 (SUP-00103) is in DRAFT status
        PurchaseRequisitionRequest request = PurchaseRequisitionRequest.builder()
                .title("Stationery & Office Supplies")
                .description("Bulk stationery purchase from draft supplier")
                .departmentId(1L)
                .categoryId(1L)
                .supplierId(3L) // supDraft (DRAFT status)
                .requesterName("Sunil Gowda")
                .requesterEmail("sunil.g@enterprise.com")
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("A4 Paper Reams")
                                .quantity(100)
                                .unitPrice(new BigDecimal("300.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Submit triggers automated compliance exception
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FLAGGED_FOR_COMPLIANCE"));

        // Verify workflow progress captures compliance flag
        mockMvc.perform(get("/api/v1/requisitions/" + reqId + "/workflow-progress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.complianceReviewRequired").value(true));

        // Compliance Officer resolves the flag
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/resolve-compliance").with(csrf())
                        .param("resolvedBy", "compliance.officer@enterprise.com")
                        .param("resolutionNotes", "Emergency procurement approved under compliance waiver."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(isIn(List.of("PENDING_APPROVAL", "APPROVED"))));
    }

    @Test
    @DisplayName("Should query pending approvals inbox for a specific approver")
    void testGetPendingApprovalsInbox() throws Exception {
        mockMvc.perform(get("/api/v1/requisitions/pending-approvals")
                        .param("approverEmail", "lead.it@enterprise.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @DisplayName("Foundation for Module 3: Should retrieve approved requisitions and mark as PO converted")
    void testModule3PurchaseOrderConversionHook() throws Exception {
        // 1. Check endpoint retrieving requisitions ready for PO
        MvcResult readyResult = mockMvc.perform(get("/api/v1/requisitions/ready-for-po"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))))
                .andReturn();

        JsonNode readyJson = objectMapper.readTree(readyResult.getResponse().getContentAsString());
        long approvedReqId = readyJson.path("data").path("content").get(0).path("id").asLong();

        // 2. Mark as converted to PO (Module 3 handoff)
        String poNumber = "PO-2026-90001";
        mockMvc.perform(post("/api/v1/requisitions/" + approvedReqId + "/mark-po-converted").with(csrf())
                        .param("poNumber", poNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PO_GENERATED"))
                .andExpect(jsonPath("$.data.associatedPoNumber").value(poNumber));

        // Verify workflow progress shows PO generated
        mockMvc.perform(get("/api/v1/requisitions/" + approvedReqId + "/workflow-progress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PO_GENERATED"))
                .andExpect(jsonPath("$.data.progressPercentage").value(100.0));
    }
}
