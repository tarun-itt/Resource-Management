package com.prm.domain.exception;

/**
 * Thrown when a business rule is violated, such as:
 * - Duplicate username or email during user creation
 * - Allocation would exceed 100% utilisation
 * - Timesheet hours exceed maximum allowed
 */
public class BusinessRuleViolationException extends RuntimeException {

    private final String ruleCode;

    public BusinessRuleViolationException(String ruleCode, String message) {
        super(message);
        this.ruleCode = ruleCode;
    }

    public String getRuleCode() {
        return ruleCode;
    }
}
