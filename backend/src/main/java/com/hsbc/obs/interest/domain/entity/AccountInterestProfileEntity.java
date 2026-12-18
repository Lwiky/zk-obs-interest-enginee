package com.hsbc.obs.interest.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "ACCOUNT_INTEREST_PROFILE")
public class AccountInterestProfileEntity {

    @Id
    @Column(name = "ACCOUNT_ID", length = 20)
    private String accountId;

    @Column(name = "CURRENCY", nullable = false, length = 3)
    private String currency;

    @Column(name = "PRODUCT_CODE", nullable = false, length = 10)
    private String productCode;

    @Column(name = "CUSTOMER_GROUP", nullable = false, length = 10)
    private String customerGroup;

    @Column(name = "STAFF_IND", nullable = false, length = 1)
    private String staffInd;

    @Column(name = "NCI_EXEMPT_IND", nullable = false, length = 1)
    private String nciExemptInd;

    @Column(name = "SCHEME_ID", nullable = false, length = 20)
    private String schemeId;

    @Column(name = "SCHEME_OVERRIDE_ID", length = 20)
    private String schemeOverrideId;

    @Column(name = "OVERRIDE_FROM_DATE")
    private LocalDate overrideFromDate;

    @Column(name = "OVERRIDE_TO_DATE")
    private LocalDate overrideToDate;

    protected AccountInterestProfileEntity() {
    }

    public AccountInterestProfileEntity(String accountId, String currency, String productCode, String customerGroup,
            String staffInd, String nciExemptInd, String schemeId, String schemeOverrideId,
            LocalDate overrideFromDate, LocalDate overrideToDate) {
        this.accountId = accountId;
        this.currency = currency;
        this.productCode = productCode;
        this.customerGroup = customerGroup;
        this.staffInd = staffInd;
        this.nciExemptInd = nciExemptInd;
        this.schemeId = schemeId;
        this.schemeOverrideId = schemeOverrideId;
        this.overrideFromDate = overrideFromDate;
        this.overrideToDate = overrideToDate;
    }

    public String accountId() { return accountId; }
    public String currency() { return currency; }
    public String productCode() { return productCode; }
    public String customerGroup() { return customerGroup; }
    public boolean staff() { return "Y".equals(staffInd); }
    public boolean nciExempt() { return "Y".equals(nciExemptInd); }
    public String schemeId() { return schemeId; }
    public String schemeOverrideId() { return schemeOverrideId; }
    public LocalDate overrideFromDate() { return overrideFromDate; }
    public LocalDate overrideToDate() { return overrideToDate; }
}
