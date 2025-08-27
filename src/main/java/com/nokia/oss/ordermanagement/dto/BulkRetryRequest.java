package com.nokia.oss.ordermanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkRetryRequest {

    private List<String> orderIds;
    private String retryReason;
    private String initiatedBy;
}
