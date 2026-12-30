package com.eventhub.checkin.rule;

import java.util.Optional;

/** Một bước trong thứ tự kiểm tra của UC-16; thứ tự chạy theo {@code @Order}. */
public interface CheckInRule {

    /**
     * @return empty nếu pass; mã lỗi (kèm tham số cho câu thông báo) nếu fail
     */
    Optional<CheckInFailure> evaluate(CheckInContext context);
}
