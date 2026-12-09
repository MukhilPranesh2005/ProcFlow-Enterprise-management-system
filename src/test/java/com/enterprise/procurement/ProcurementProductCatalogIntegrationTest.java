package com.enterprise.procurement;

import com.enterprise.procurement.catalog.AvailabilityStatus;
import com.enterprise.procurement.catalog.dto.*;
import com.enterprise.procurement.requisition.RequisitionPriority;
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
public class ProcurementProductCatalogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("1. Product Search: Should retrieve seeded products and search by keyword and code")
    void testProductSearchAndFiltering() throws Exception {
        // Retrieve seeded catalog
        mockMvc.perform(get("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(4))))
                .andExpect(jsonPath("$.data.content[0].productCode").exists());

        // Search by keyword "MacBook"
        mockMvc.perform(get("/api/v1/products")
                        .param("searchTerm", "MacBook")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.content[0].productCode").value("PRD-1001"));

        // Retrieve by exact code
        mockMvc.perform(get("/api/v1/products/code/PRD-1002")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value(containsString("Dell UltraSharp")));
    }

    @Test
    @DisplayName("2. Category Filtering: Should filter products by category ID")
    void testCategoryFiltering() throws Exception {
        // Filter by Hardware category (ID 1)
        mockMvc.perform(get("/api/v1/products")
                        .param("categoryId", "1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("3 & 4. Supplier Comparison & Total Cost Calculation: Should compare suppliers and compute financial breakdown")
    void testSupplierComparisonAndFinancialCalculation() throws Exception {
        // Compare suppliers for MacBook Pro (PRD-1001, id 1) at quantity 2
        MvcResult result = mockMvc.perform(get("/api/v1/products/1/compare-suppliers")
                        .param("quantity", "2")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.productCode").value("PRD-1001"))
                .andExpect(jsonPath("$.data.requestedQuantity").value(2))
                .andExpect(jsonPath("$.data.suppliers", hasSize(greaterThanOrEqualTo(2))))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode suppliers = json.path("data").path("suppliers");

        // Apex Systems (SUP-00101): Unit price 345,000, qty 2 -> subtotal 690,000
        // Discount 2% = 13,800 -> Taxable = 676,200
        // Tax 18% = 121,716 -> Shipping = 500 -> Total = 798,416.00
        JsonNode apex = null;
        JsonNode cloud = null;
        for (JsonNode s : suppliers) {
            if ("SUP-00101".equals(s.path("supplierCode").asText())) {
                apex = s;
            } else if ("SUP-00102".equals(s.path("supplierCode").asText())) {
                cloud = s;
            }
        }

        assertNotNull(apex, "Apex supplier offering should be present");
        assertTrue(apex.path("supplierEligible").asBoolean(), "Apex (ACTIVE) must be marked eligible");
        assertEquals(690000.0, apex.path("subtotal").asDouble(), 0.01);
        assertEquals(798416.0, apex.path("estimatedTotalCost").asDouble(), 0.01);
        assertNotNull(apex.path("performanceGrade").asText());
        assertFalse("UNRATED".equals(apex.path("performanceGrade").asText()));

        // CloudScale (SUP-00102) is in PENDING_APPROVAL status -> Ineligible
        assertNotNull(cloud, "CloudScale offering should be present");
        assertFalse(cloud.path("supplierEligible").asBoolean(), "CloudScale (PENDING_APPROVAL) must be marked ineligible");
        assertFalse(cloud.path("recommended").asBoolean(), "Ineligible supplier must never be recommended");

        // Transparent recommendation: Apex should be recommended
        assertEquals(1L, json.path("data").path("recommendedSupplierId").asLong());
        assertTrue(json.path("data").path("recommendationSummary").asText().contains("Recommended: Apex Systems"));
    }

    @Test
    @DisplayName("5. Minimum Order Quantity (MOQ): Should penalize or flag when requested qty is below MOQ")
    void testMoqValidationInComparison() throws Exception {
        // Chair (PRD-1004, id 4) has MOQ = 2
        MvcResult result = mockMvc.perform(get("/api/v1/products/4/compare-suppliers")
                        .param("quantity", "1") // Quantity 1 is below MOQ 2
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode suppliers = json.path("data").path("suppliers");
        assertFalse(suppliers.get(0).path("moqSatisfied").asBoolean());
        assertFalse(suppliers.get(0).path("recommended").asBoolean());
    }

    @Test
    @DisplayName("6. Ineligible Supplier Exclusion: Inactive or draft suppliers must be excluded from recommendations")
    void testIneligibleSupplierExclusion() throws Exception {
        // Dell Monitor (PRD-1002, id 2) has offerings from supApex (ACTIVE) and supDraft (DRAFT)
        MvcResult result = mockMvc.perform(get("/api/v1/products/2/compare-suppliers")
                        .param("quantity", "1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode suppliers = json.path("data").path("suppliers");

        for (JsonNode s : suppliers) {
            if ("SUP-00103".equals(s.path("supplierCode").asText())) {
                assertFalse(s.path("supplierEligible").asBoolean(), "Draft supplier must not be eligible");
                assertEquals(0.0, s.path("recommendationScore").asDouble());
            }
        }
    }

    @Test
    @DisplayName("7. Empty Catalog Behavior: Proper response when product has no offerings")
    void testProductWithoutOfferings() throws Exception {
        // Create a new product without offerings
        ProductRequest newProd = ProductRequest.builder()
                .name("Unlisted Specialized Server Bracket")
                .categoryId(1L)
                .specifications("Custom steel bracket")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/products").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newProd)))
                .andExpect(status().isCreated())
                .andReturn();

        long createdId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Compare suppliers for offering-less product
        mockMvc.perform(get("/api/v1/products/" + createdId + "/compare-suppliers")
                        .param("quantity", "1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suppliers", hasSize(0)))
                .andExpect(jsonPath("$.data.recommendationSummary").value(containsString("No active supplier offerings found")));
    }

    @Test
    @DisplayName("8. Requisition Creation from Product Selection: Seamless integration with Module 2")
    void testCreateRequisitionFromProductSelection() throws Exception {
        // User selects MacBook Pro (PRD-1001, id 1) and eligible supplier supApex (id 1)
        RequisitionFromProductRequest req = RequisitionFromProductRequest.builder()
                .productId(1L)
                .supplierId(1L)
                .quantity(3)
                .departmentId(1L) // IT Department
                .title("Senior Engineering Team Workstations")
                .requesterName("Nidhi Kapoor")
                .requesterEmail("nidhi.k@enterprise.com")
                .priority(RequisitionPriority.HIGH)
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/products/create-requisition").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.requisitionNumber").value(startsWith("PR-")))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.departmentId").value(1))
                .andExpect(jsonPath("$.data.supplierId").value(1))
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(345000.0))
                .andExpect(jsonPath("$.data.items[0].quantity").value(3))
                .andExpect(jsonPath("$.data.totalEstimatedAmount").value(1035000.0))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        long prId = json.path("data").path("id").asLong();

        // Verify the created requisition can immediately submit into the existing workflow engine!
        mockMvc.perform(post("/api/v1/requisitions/" + prId + "/submit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"));
    }

    @Test
    @DisplayName("9. Catalog Metrics: Should calculate accurate product and inventory visibility metrics")
    void testCatalogMetrics() throws Exception {
        mockMvc.perform(get("/api/v1/products/metrics")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalCatalogProducts").value(greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.data.productsWithVerifiedAvailability").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.productsByCategory").isMap());
    }
}
