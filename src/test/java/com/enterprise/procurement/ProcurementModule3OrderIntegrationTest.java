package com.enterprise.procurement;

import com.enterprise.procurement.order.OrderStatus;
import com.enterprise.procurement.order.dto.*;
import com.enterprise.procurement.requisition.RequisitionPriority;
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
public class ProcurementModule3OrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should retrieve seeded purchase orders and verify partial fulfillment state")
    void testGetSeededPurchaseOrders() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/purchase-orders")
                        .param("status", "PARTIALLY_DELIVERED")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.content[0].orderNumber").value(startsWith("PO-")))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode firstOrder = json.path("data").path("content").get(0);
        assertEquals("PARTIALLY_DELIVERED", firstOrder.path("status").asText());
        assertEquals(60.0, firstOrder.path("fulfillmentPercentage").asDouble());
    }

    @Test
    @DisplayName("Should successfully generate Purchase Order from an approved Requisition")
    void testGeneratePoFromApprovedRequisition() throws Exception {
        // 1. Create a Requisition
        PurchaseRequisitionRequest req = PurchaseRequisitionRequest.builder()
                .title("Office Stationery & Printer Ink")
                .description("Quarterly office supplies")
                .departmentId(1L) // IT
                .categoryId(1L)   // Hardware
                .supplierId(1L)   // supApex (ACTIVE)
                .requesterName("Naveen Kumar")
                .requesterEmail("naveen.k@enterprise.com")
                .priority(RequisitionPriority.MEDIUM)
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("Laser Printer Toner Cartridge")
                                .quantity(4)
                                .unitPrice(new BigDecimal("5000.00")) // 20,000 -> Tier 1 (0 to 50k)
                                .unitOfMeasure("UNITS")
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // 2. Submit Requisition
        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/submit").with(csrf()))
                .andExpect(status().isOk());

        // 3. Approve Tier 1
        ApprovalActionRequest approval = ApprovalActionRequest.builder()
                .action(ApprovalActionRequest.ActionType.APPROVE)
                .approverEmail("lead.it@enterprise.com")
                .comments("Approved for standard departmental printing needs.")
                .build();

        mockMvc.perform(post("/api/v1/requisitions/" + reqId + "/approval").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approval)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // 4. Generate Purchase Order from this Approved Requisition
        GeneratePoFromRequisitionRequest poReq = GeneratePoFromRequisitionRequest.builder()
                .requisitionId(reqId)
                .expectedDeliveryDate(LocalDate.now().plusWeeks(2))
                .deliveryAddress("IT Operations Bay 2, Tech Park")
                .paymentTerms("Net 30 Days")
                .notes("Handle toner cartridges with care.")
                .build();

        MvcResult poResult = mockMvc.perform(post("/api/v1/purchase-orders/generate-from-requisition").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(poReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderNumber").value(startsWith("PO-")))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.subtotalAmount").value(20000.0))
                .andExpect(jsonPath("$.data.taxAmount").value(3600.0)) // 18% of 20,000
                .andExpect(jsonPath("$.data.totalAmount").value(23600.0))
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andReturn();

        String poNumber = objectMapper.readTree(poResult.getResponse().getContentAsString())
                .path("data").path("orderNumber").asText();

        // 5. Verify the source requisition is now in PO_GENERATED status and points to this PO
        mockMvc.perform(get("/api/v1/requisitions/" + reqId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PO_GENERATED"))
                .andExpect(jsonPath("$.data.associatedPoNumber").value(poNumber));
    }

    @Test
    @DisplayName("Should prevent PO generation from unapproved requisition")
    void testPreventPoGenerationFromUnapprovedRequisition() throws Exception {
        // Create draft requisition without submitting or approving
        PurchaseRequisitionRequest req = PurchaseRequisitionRequest.builder()
                .title("Unapproved Draft Requisition")
                .departmentId(1L)
                .categoryId(1L)
                .requesterName("Tester")
                .requesterEmail("tester@enterprise.com")
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription("Test Item")
                                .quantity(1)
                                .unitPrice(new BigDecimal("1000.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/requisitions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        GeneratePoFromRequisitionRequest poReq = GeneratePoFromRequisitionRequest.builder()
                .requisitionId(reqId)
                .build();

        mockMvc.perform(post("/api/v1/purchase-orders/generate-from-requisition").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(poReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Status Transition"));
    }

    @Test
    @DisplayName("Should manage full PO lifecycle: Issue -> Confirm -> Goods Receipt -> Deliver -> Close")
    void testFullPoLifecycleToClosure() throws Exception {
        // 1. Create a manual PO
        PurchaseOrderRequest poReq = PurchaseOrderRequest.builder()
                .supplierId(1L)
                .departmentId(1L)
                .title("Testing Network Cables Procurement")
                .expectedDeliveryDate(LocalDate.now().plusWeeks(1))
                .items(List.of(
                        PurchaseOrderItemDto.builder()
                                .itemDescription("Cat6 Ethernet Cable (100m Drum)")
                                .orderedQuantity(10)
                                .unitPrice(new BigDecimal("2500.00"))
                                .unitOfMeasure("DRUMS")
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/purchase-orders").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(poReq)))
                .andExpect(status().isCreated())
                .andReturn();

        long poId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // 2. Issue PO
        mockMvc.perform(patch("/api/v1/purchase-orders/" + poId + "/issue").with(csrf())
                        .param("issuedBy", "procurement.agent@enterprise.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ISSUED"))
                .andExpect(jsonPath("$.data.issueDate").exists());

        // 3. Vendor confirms PO
        mockMvc.perform(patch("/api/v1/purchase-orders/" + poId + "/confirm").with(csrf())
                        .param("confirmedBy", "vendor.contact@apextech.com")
                        .param("confirmedDeliveryDate", LocalDate.now().plusDays(5).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.confirmationDate").exists());

        // Get line item id
        MvcResult getResult = mockMvc.perform(get("/api/v1/purchase-orders/" + poId)).andReturn();
        long itemId = objectMapper.readTree(getResult.getResponse().getContentAsString())
                .path("data").path("items").get(0).path("id").asLong();

        // 4. Record 100% Goods Receipt (All 10 drums delivered)
        GoodsReceiptRequest grn = GoodsReceiptRequest.builder()
                .deliveryNoteNumber("DN-CABLES-101")
                .carrierName("FedEx Logistics")
                .receivedBy("Karthik - Inventory QA")
                .inspectionRemarks("All 10 cable drums inspected and continuity verified.")
                .items(List.of(
                        GoodsReceiptItemRequest.builder()
                                .orderItemId(itemId)
                                .quantityReceived(10)
                                .quantityRejected(0)
                                .build()
                ))
                .build();

        mockMvc.perform(post("/api/v1/purchase-orders/" + poId + "/goods-receipts").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(grn)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.receiptNumber").value(startsWith("GRN-")));

        // Verify PO transitioned automatically to DELIVERED with 100% fulfillment
        mockMvc.perform(get("/api/v1/purchase-orders/" + poId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERED"))
                .andExpect(jsonPath("$.data.fulfillmentPercentage").value(100.0))
                .andExpect(jsonPath("$.data.actualDeliveryDate").exists());

        // 5. Close the delivered PO
        mockMvc.perform(patch("/api/v1/purchase-orders/" + poId + "/close").with(csrf())
                        .param("closedBy", "finance.head@enterprise.com")
                        .param("remarks", "Invoice matched with GRN. Payment released."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
    }

    @Test
    @DisplayName("Should prevent over-receipt exceeding ordered quantity")
    void testOverReceiptPrevention() throws Exception {
        PurchaseOrderRequest poReq = PurchaseOrderRequest.builder()
                .supplierId(1L)
                .departmentId(1L)
                .title("Small Peripheral Batch")
                .items(List.of(
                        PurchaseOrderItemDto.builder()
                                .itemDescription("USB-C Flash Drive 64GB")
                                .orderedQuantity(5)
                                .unitPrice(new BigDecimal("600.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/purchase-orders").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(poReq)))
                .andExpect(status().isCreated())
                .andReturn();

        long poId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Issue PO
        mockMvc.perform(patch("/api/v1/purchase-orders/" + poId + "/issue").with(csrf())).andExpect(status().isOk());

        MvcResult getResult = mockMvc.perform(get("/api/v1/purchase-orders/" + poId)).andReturn();
        long itemId = objectMapper.readTree(getResult.getResponse().getContentAsString())
                .path("data").path("items").get(0).path("id").asLong();

        // Attempt to receive 6 units when only 5 were ordered
        GoodsReceiptRequest excessGrn = GoodsReceiptRequest.builder()
                .receivedBy("Receiver")
                .items(List.of(
                        GoodsReceiptItemRequest.builder()
                                .orderItemId(itemId)
                                .quantityReceived(6) // Excess!
                                .build()
                ))
                .build();

        mockMvc.perform(post("/api/v1/purchase-orders/" + poId + "/goods-receipts").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(excessGrn)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("Business Rule Violation"));
    }

    @Test
    @DisplayName("Should cancel purchase order and record reason")
    void testCancelPurchaseOrder() throws Exception {
        PurchaseOrderRequest poReq = PurchaseOrderRequest.builder()
                .supplierId(1L)
                .departmentId(1L)
                .title("Cancelled Order Test")
                .items(List.of(
                        PurchaseOrderItemDto.builder()
                                .itemDescription("Obsolete Model Part")
                                .orderedQuantity(2)
                                .unitPrice(new BigDecimal("1000.00"))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/purchase-orders").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(poReq)))
                .andExpect(status().isCreated())
                .andReturn();

        long poId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(patch("/api/v1/purchase-orders/" + poId + "/cancel").with(csrf())
                        .param("reason", "Project discontinued"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.cancellationReason").value("Project discontinued"));
    }

    @Test
    @DisplayName("Should provide real-time fulfillment visibility summary with delivery and overdue tracking")
    void testGetFulfillmentSummary() throws Exception {
        // Query the seeded partially delivered PO (ID = 1)
        mockMvc.perform(get("/api/v1/purchase-orders/1/fulfillment-summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderNumber").value(startsWith("PO-")))
                .andExpect(jsonPath("$.data.fulfillmentPercentage").value(60.0))
                .andExpect(jsonPath("$.data.totalOrderedQuantity").value(5))
                .andExpect(jsonPath("$.data.totalReceivedQuantity").value(3))
                .andExpect(jsonPath("$.data.totalRemainingQuantity").value(2))
                .andExpect(jsonPath("$.data.goodsReceiptHistory", hasSize(1)));
    }

    @Test
    @DisplayName("Should provide enterprise-wide procurement status and spend metrics")
    void testGetProcurementMetrics() throws Exception {
        mockMvc.perform(get("/api/v1/purchase-orders/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalPurchaseOrders", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalCommittedSpend").exists())
                .andExpect(jsonPath("$.data.ordersByStatus.PARTIALLY_DELIVERED", greaterThanOrEqualTo(1)));
    }
}
