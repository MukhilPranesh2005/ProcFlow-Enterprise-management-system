package com.enterprise.procurement.requisition.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalActionRequest {

    public enum ActionType {
        APPROVE,
        REJECT,
        REQUEST_REVISION
    }

    @NotNull(message = "Action type is required (APPROVE, REJECT, REQUEST_REVISION)")
    private ActionType action;

    @NotBlank(message = "Approver email is required")
    @Email(message = "Must be a valid email format")
    private String approverEmail;

    private String comments;
}
