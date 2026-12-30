package com.eventhub.cashier.service;

import com.eventhub.cashier.dto.AdjustmentNoteDTO;
import com.eventhub.cashier.dto.LedgerQueryDTO;
import com.eventhub.cashier.vo.LedgerEventVO;
import com.eventhub.cashier.vo.LedgerItemVO;
import com.eventhub.cashier.vo.LedgerSummaryVO;
import com.eventhub.common.api.PageResponse;

import java.util.List;

public interface LedgerService {

    PageResponse<LedgerItemVO> list(LedgerQueryDTO query);

    LedgerSummaryVO summary(LedgerQueryDTO query);

    List<LedgerEventVO> events();

    LedgerItemVO getByVoucherCode(String voucherCode);

    LedgerItemVO updateAdjustmentNote(String voucherCode, AdjustmentNoteDTO dto);
}
