package com.eventhub.cashier.service;

import com.eventhub.cashier.dto.AdjustmentNoteDTO;
import com.eventhub.cashier.dto.LedgerQueryDTO;
import com.eventhub.cashier.vo.LedgerItemVO;
import com.eventhub.common.api.PageResponse;

public interface LedgerService {

    PageResponse<LedgerItemVO> list(LedgerQueryDTO query);

    LedgerItemVO getByVoucherCode(String voucherCode);

    LedgerItemVO updateAdjustmentNote(String voucherCode, AdjustmentNoteDTO dto);
}
