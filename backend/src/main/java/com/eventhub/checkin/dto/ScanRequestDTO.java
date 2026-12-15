package com.eventhub.checkin.dto;

import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScanRequestDTO {

    private String qrToken;
    private String code;

    @AssertTrue(message = "Cần qrToken hoặc code")
    public boolean isTokenOrCodePresent() {
        return (qrToken != null && !qrToken.isBlank()) || (code != null && !code.isBlank());
    }
}
