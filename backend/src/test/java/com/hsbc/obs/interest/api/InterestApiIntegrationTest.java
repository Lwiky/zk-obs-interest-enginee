package com.hsbc.obs.interest.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hsbc.obs.interest.repository.DailyAccrualRepository;
import com.hsbc.obs.interest.repository.InterestAdjustmentRepository;
import com.hsbc.obs.interest.repository.PostingInstructionRepository;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InterestApiIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired DailyAccrualRepository accrualRepository;
    @Autowired InterestAdjustmentRepository adjustmentRepository;
    @Autowired PostingInstructionRepository postingRepository;

    @Test
    void healthReturnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/interest/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));
    }

    @Test
    void tc001CalculationPersistsExactResultAndReplayIsIdempotent() throws Exception {
        Map<String, Object> request = Map.of(
                "accountId", "ACC-001",
                "currency", "HKD",
                "calculationDate", "2001-02-03",
                "nextProcessingDate", "2001-02-05",
                "dayEndLedgerBalance", "450000.00",
                "totalRelationshipBalance", "450000.00",
                "openingAccruedInterest", "1000.00000",
                "isStaff", false,
                "nciExemption", false,
                "idempotencyKey", "IT-TC-001");

        MvcResult first = mockMvc.perform(post("/api/v1/interest/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resolvedSchemeId", is("SCH-HKD-STD-01")))
                .andExpect(jsonPath("$.dailyRateFactor", is("0.00019178082191")))
                .andExpect(jsonPath("$.dailyAccrualStored", is("172.60273")))
                .andExpect(jsonPath("$.displayAmount", is("172.60")))
                .andExpect(jsonPath("$.interestType", is("CREDIT")))
                .andReturn();

        JsonNode body = objectMapper.readTree(first.getResponse().getContentAsString());
        mockMvc.perform(post("/api/v1/interest/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicateReplay", is(true)))
                .andExpect(jsonPath("$.id", is(body.get("id").asText())));
        assertThat(accrualRepository.findByIdempotencyKey("IT-TC-001")).isPresent();

        mockMvc.perform(get("/api/v1/interest/calculations/" + body.get("id").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyAccrualStored", is("172.60273")));
        mockMvc.perform(get("/api/v1/interest/accounts/ACC-001/accruals"))
                .andExpect(status().isOk());
    }

    @Test
    void adjustmentCreatesDeltaAndReplayDoesNotDuplicate() throws Exception {
        Map<String, Object> request = Map.of(
                "accountId", "ACC-022",
                "valueDate", "2026-12-01",
                "postingDate", "2026-12-04",
                "balanceDelta", "50000.00",
                "annualRate", "0.05",
                "elapsedDays", 3,
                "dayCountMethod", "C",
                "reasonCode", "BACKDATED_DEPOSIT",
                "idempotencyKey", "IT-TC-022");

        mockMvc.perform(post("/api/v1/interest/adjustments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deltaAmount", is("20.54794")))
                .andExpect(jsonPath("$.duplicateReplay", is(false)));
        mockMvc.perform(post("/api/v1/interest/adjustments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicateReplay", is(true)));
        assertThat(adjustmentRepository.findByIdempotencyKey("IT-TC-022")).isPresent();
    }

    @Test
    void capitalizationProvesRollForwardAndReplayIsIdempotent() throws Exception {
        Map<String, Object> request = Map.of(
                "accountId", "ACC-024",
                "periodStart", "2026-12-01",
                "periodEnd", "2026-12-31",
                "idempotencyKey", "IT-TC-024");

        MvcResult first = mockMvc.perform(post("/api/v1/interest/capitalizations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.openingAccrual", is("1000.00000")))
                .andExpect(jsonPath("$.dailyAccruals", is("100.00000")))
                .andExpect(jsonPath("$.adjustments", is("20.00000")))
                .andExpect(jsonPath("$.capitalizedAmount", is("1120.00000")))
                .andExpect(jsonPath("$.closingAccrual", is("0.00000")))
                .andExpect(jsonPath("$.reconciliationStatus", is("BALANCED")))
                .andReturn();
        JsonNode body = objectMapper.readTree(first.getResponse().getContentAsString());

        mockMvc.perform(post("/api/v1/interest/capitalizations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicateReplay", is(true)))
                .andExpect(jsonPath("$.postingInstructionId", is(body.get("postingInstructionId").asText())));
        assertThat(postingRepository.findByIdempotencyKey("IT-TC-024")).isPresent();

        mockMvc.perform(get("/api/v1/interest/accounts/ACC-024/reconciliation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.closingAccrual", is("0.00000")));
    }

    @Test
    void fallbackAndNegativeCreditInterestFollowBoundaryRules() throws Exception {
        Map<String, Object> fallback = Map.of(
                "accountId", "ACC-025", "currency", "USD", "calculationDate", "2026-12-02",
                "nextProcessingDate", "2026-12-03", "dayEndLedgerBalance", "100000.00",
                "totalRelationshipBalance", "100000.00", "openingAccruedInterest", "0.00000",
                "isStaff", false, "nciExemption", false, "idempotencyKey", "IT-TC-025");
        mockMvc.perform(post("/api/v1/interest/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fallback)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appliedRate", is("0.000010000")))
                .andExpect(jsonPath("$.dailyAccrualStored", is("0.00277")));

        Map<String, Object> nci = Map.of(
                "accountId", "ACC-017", "currency", "EUR", "calculationDate", "2026-12-01",
                "nextProcessingDate", "2026-12-02", "dayEndLedgerBalance", "100000.00",
                "totalRelationshipBalance", "100000.00", "openingAccruedInterest", "0.00000",
                "isStaff", false, "nciExemption", false, "idempotencyKey", "IT-TC-017");
        mockMvc.perform(post("/api/v1/interest/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(nci)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.interestType", is("NCI")))
                .andExpect(jsonPath("$.dailyAccrualStored", is("-1.36986")))
                .andExpect(jsonPath("$.displayAmount", is("1.37")));
    }

    @Test
    void validationAndUnknownAccountReturnStableErrors() throws Exception {
        Map<String, Object> unknown = Map.of(
                "accountId", "MISSING", "currency", "HKD", "calculationDate", "2026-12-01",
                "nextProcessingDate", "2026-12-02", "dayEndLedgerBalance", "1.00",
                "totalRelationshipBalance", "1.00", "openingAccruedInterest", "0.00000",
                "isStaff", false, "nciExemption", false, "idempotencyKey", "IT-UNKNOWN");
        mockMvc.perform(post("/api/v1/interest/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unknown)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("ACCOUNT_NOT_FOUND")));
    }
}
