package com.eventhub.report.vo;

import com.eventhub.event.vo.EventListVO;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

/** Số liệu UC-22. Khoảng lọc [from, to) áp dụng cho các số ghi rõ bên dưới, các số còn lại là hiện tại. */
@Getter
@Builder
public class DashboardVO {

    private long activeUsers;
    private long publishedEvents;
    /** Đang mở đăng ký tại thời điểm xem. */
    private long openEvents;
    /** Sự kiện bắt đầu trong khoảng lọc; không lọc thì tính tháng hiện tại. */
    private long eventsInPeriod;
    /** Theo ngày đăng ký. */
    private long totalRegistrations;
    /** Confirmed + CheckedIn, theo ngày đăng ký. */
    private long validTickets;
    /** Theo ngày đăng ký. */
    private long checkedIn;
    /** CheckedIn / (CheckedIn + NoShow) trên sự kiện Completed, theo giờ bắt đầu. Null khi chưa có dữ liệu. */
    private Double checkInRate;
    /** Bốn số tiền theo ngày lập phiếu. */
    private long receiptTotal;
    private long payoutRefundTotal;
    private long penaltyTotal;
    private long netRevenue;
    /** Việc cần xử lý, hiện tại. */
    private long pendingPayments;
    private long pendingRefunds;
    private List<EventListVO> upcomingEvents;
}
