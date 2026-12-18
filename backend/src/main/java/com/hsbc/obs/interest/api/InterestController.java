package com.hsbc.obs.interest.api;

import com.hsbc.obs.interest.api.dto.AdjustmentRequest;
import com.hsbc.obs.interest.api.dto.AdjustmentResponse;
import com.hsbc.obs.interest.api.dto.CalculationRequest;
import com.hsbc.obs.interest.api.dto.CalculationResponse;
import com.hsbc.obs.interest.api.dto.CapitalizationRequest;
import com.hsbc.obs.interest.api.dto.CapitalizationResponse;
import com.hsbc.obs.interest.api.dto.DailyAccrualResponse;
import com.hsbc.obs.interest.api.dto.MarketRateResponse;
import com.hsbc.obs.interest.api.dto.ReconciliationResponse;
import com.hsbc.obs.interest.api.dto.SchemeResponse;
import com.hsbc.obs.interest.service.AdjustmentApiService;
import com.hsbc.obs.interest.service.CapitalizationApiService;
import com.hsbc.obs.interest.service.InterestApiService;
import com.hsbc.obs.interest.service.OperationResult;
import com.hsbc.obs.interest.service.ReconciliationApiService;
import com.hsbc.obs.interest.service.ReferenceDataService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/interest")
public class InterestController {

    private final InterestApiService interestService;
    private final AdjustmentApiService adjustmentService;
    private final CapitalizationApiService capitalizationService;
    private final ReconciliationApiService reconciliationService;
    private final ReferenceDataService referenceDataService;

    public InterestController(
            InterestApiService interestService,
            AdjustmentApiService adjustmentService,
            CapitalizationApiService capitalizationService,
            ReconciliationApiService reconciliationService,
            ReferenceDataService referenceDataService) {
        this.interestService = interestService;
        this.adjustmentService = adjustmentService;
        this.capitalizationService = capitalizationService;
        this.reconciliationService = reconciliationService;
        this.referenceDataService = referenceDataService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @PostMapping("/calculations")
    public ResponseEntity<CalculationResponse> calculate(
            @Valid @RequestBody CalculationRequest request,
            @RequestHeader(value = "X-Actor-Id", required = false) String actor) {
        OperationResult<CalculationResponse> result = interestService.calculate(request, actor);
        return ResponseEntity.status(result.duplicateReplay() ? HttpStatus.OK : HttpStatus.CREATED).body(result.body());
    }

    @GetMapping("/calculations/{calculationId}")
    public CalculationResponse getCalculation(@PathVariable String calculationId) {
        return interestService.getCalculation(calculationId);
    }

    @GetMapping("/accounts/{accountId}/accruals")
    public List<DailyAccrualResponse> accruals(@PathVariable String accountId) {
        return interestService.accruals(accountId);
    }

    @PostMapping("/adjustments")
    public ResponseEntity<AdjustmentResponse> adjustment(
            @Valid @RequestBody AdjustmentRequest request,
            @RequestHeader(value = "X-Actor-Id", required = false) String actor) {
        OperationResult<AdjustmentResponse> result = adjustmentService.create(request, actor);
        return ResponseEntity.status(result.duplicateReplay() ? HttpStatus.OK : HttpStatus.CREATED).body(result.body());
    }

    @PostMapping("/capitalizations")
    public ResponseEntity<CapitalizationResponse> capitalization(
            @Valid @RequestBody CapitalizationRequest request,
            @RequestHeader(value = "X-Actor-Id", required = false) String actor) {
        OperationResult<CapitalizationResponse> result = capitalizationService.create(request, actor);
        return ResponseEntity.status(result.duplicateReplay() ? HttpStatus.OK : HttpStatus.CREATED).body(result.body());
    }

    @GetMapping("/accounts/{accountId}/reconciliation")
    public ReconciliationResponse reconciliation(@PathVariable String accountId) {
        return reconciliationService.get(accountId);
    }

    @GetMapping("/schemes")
    public List<SchemeResponse> schemes() {
        return referenceDataService.schemes();
    }

    @GetMapping("/market-rates")
    public List<MarketRateResponse> marketRates(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fixingDate) {
        return referenceDataService.marketRates(fixingDate);
    }
}
