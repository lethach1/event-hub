package com.eventhub.notification;

import com.eventhub.cashier.entity.Payout;
import com.eventhub.cashier.entity.Receipt;
import com.eventhub.common.util.MoneyUtils;
import com.eventhub.common.util.TimeUtils;
import com.eventhub.config.AppProperties;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventFormat;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.settings.service.SettingsService;
import com.eventhub.settings.vo.PaymentInfoVO;
import com.eventhub.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Dựng 12 loại email của SRS UC-24. Gọi bên trong transaction nghiệp vụ; email chỉ được gửi sau khi commit
 * (xem {@link EmailDispatcher}).
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final ApplicationEventPublisher publisher;
    private final SettingsService settingsService;
    private final AppProperties appProperties;

    /** EM-01, EM-02 hoặc EM-04 tùy trạng thái lượt vừa tạo. */
    public void registrationCreated(Registration reg, long waitlistPosition) {
        Event event = reg.getEvent();
        EmailBody body = greeting(reg.getUser());
        switch (reg.getStatus()) {
            case CONFIRMED -> {
                body.line("Bạn đã đăng ký thành công sự kiện " + event.getTitle() + ".");
                eventRows(body, event);
                ticketRows(body, reg);
                publish("EM-01", reg, "Vé tham gia: " + event.getTitle(), body, true);
            }
            case PENDING_PAYMENT -> {
                body.line("Bạn đã giữ chỗ sự kiện " + event.getTitle() + ". Vui lòng thanh toán để nhận vé.");
                paymentRows(body, reg);
                eventRows(body, event);
                publish("EM-02", reg, "Hướng dẫn thanh toán: " + event.getTitle(), body, false);
            }
            case WAITLISTED -> {
                body.line("Sự kiện " + event.getTitle() + " đã đủ chỗ, bạn đang ở vị trí " + waitlistPosition
                        + " trong danh sách chờ.");
                body.line("Khi có người hủy hoặc hết hạn giữ chỗ, hệ thống tự chuyển người đăng ký sớm nhất lên "
                        + "và gửi email cho bạn.");
                eventRows(body, event);
                publish("EM-04", reg, "Danh sách chờ: " + event.getTitle(), body, false);
            }
            default -> throw new IllegalArgumentException("Không có email cho trạng thái " + reg.getStatus());
        }
    }

    /** EM-03. */
    public void paymentConfirmed(Registration reg, Receipt receipt) {
        EmailBody body = greeting(reg.getUser())
                .line("Ban tổ chức đã nhận tiền của bạn cho sự kiện " + reg.getEvent().getTitle() + ".")
                .row("Mã phiếu thu", receipt.getCode())
                .row("Số tiền", MoneyUtils.format(receipt.getAmount()));
        eventRows(body, reg.getEvent());
        ticketRows(body, reg);
        publish("EM-03", reg, "Đã nhận thanh toán, vé của bạn: " + reg.getEvent().getTitle(), body, true);
    }

    /** EM-05. */
    public void promotedFromWaitlist(Registration reg) {
        boolean confirmed = reg.getStatus() == RegistrationStatus.CONFIRMED;
        EmailBody body = greeting(reg.getUser())
                .line("Đã có chỗ trống: bạn được chuyển từ danh sách chờ của sự kiện " + reg.getEvent().getTitle()
                        + (confirmed ? " và đã có vé." : " sang chờ thanh toán."));
        if (!confirmed) {
            paymentRows(body, reg);
        }
        eventRows(body, reg.getEvent());
        if (confirmed) {
            ticketRows(body, reg);
        }
        publish("EM-05", reg, "Bạn đã có chỗ: " + reg.getEvent().getTitle(), body, confirmed);
    }

    /** EM-06. */
    public void holdExpired(Registration reg) {
        EmailBody body = greeting(reg.getUser())
                .line("Lượt đăng ký " + reg.getCode() + " của sự kiện " + reg.getEvent().getTitle()
                        + " đã hết hạn giữ chỗ và bị hủy giữ chỗ.")
                .line("Bạn có thể đăng ký lại nếu sự kiện còn chỗ.")
                .link("Xem sự kiện", appProperties.getFrontendUrl() + "/events/" + reg.getEvent().getId());
        publish("EM-06", reg, "Hết hạn giữ chỗ: " + reg.getEvent().getTitle(), body, false);
    }

    /** EM-07: chỉ dựng; job gửi trực tiếp để biết kết quả và gửi lại nếu lỗi. */
    public EmailMessage reminder(Registration reg, String mark) {
        EmailBody body = greeting(reg.getUser())
                .line("Nhắc bạn sự kiện " + reg.getEvent().getTitle() + " sắp diễn ra.");
        eventRows(body, reg.getEvent());
        ticketRows(body, reg);
        return message("EM-07", reg, mark, "Nhắc lịch: " + reg.getEvent().getTitle(), body, true);
    }

    /** EM-08. */
    public void eventCancelled(Registration reg, String reason, boolean refundable) {
        EmailBody body = greeting(reg.getUser())
                .line("Sự kiện " + reg.getEvent().getTitle() + " đã bị ban tổ chức hủy.")
                .row("Lý do", reason)
                .row("Mã đăng ký", reg.getCode());
        if (refundable) {
            body.line("Bạn sẽ được hoàn đủ " + MoneyUtils.format(reg.getAmountDue()) + ", không bị trừ tiền phạt.");
        }
        publish("EM-08", reg, "Sự kiện bị hủy: " + reg.getEvent().getTitle(), body, false);
    }

    /** EM-09. Một lượt có thể nhận nhiều lần nên mỗi lần đổi dùng một {@code mark} riêng. */
    public void eventChanged(Registration reg, EventPlan before, Instant changedAt) {
        Event event = reg.getEvent();
        EventPlan after = EventPlan.of(event);
        EmailBody body = greeting(reg.getUser())
                .line("Sự kiện " + event.getTitle() + " có thay đổi về thời gian hoặc địa điểm.")
                .row("Thời gian cũ", before.time()).row("Địa điểm cũ", before.place())
                .row("Thời gian mới", after.time()).row("Địa điểm mới", after.place());
        publisher.publishEvent(message("EM-09", reg, "T" + changedAt.toEpochMilli(),
                "Thay đổi lịch: " + event.getTitle(), body, false));
    }

    /** EM-10. */
    public void refundCompleted(Registration reg, Payout payout) {
        EmailBody body = greeting(reg.getUser())
                .line("Ban tổ chức đã xử lý hoàn tiền cho sự kiện " + reg.getEvent().getTitle() + ".")
                .row("Mã phiếu chi", payout.getCode())
                .row("Số đã thu", MoneyUtils.format(payout.getAmountReceived()))
                .row("Tiền phạt", MoneyUtils.format(payout.getPenaltyAmount()))
                .row("Lý do phạt", payout.getPenaltyReason())
                .row("Số thực hoàn", MoneyUtils.format(payout.getRefundAmount()));
        publish("EM-10", reg, "Đã hoàn tiền: " + reg.getEvent().getTitle(), body, false);
    }

    /** EM-11. */
    public void registrationBlocked(User user, Registration reg, long noShowCount, LocalDate until) {
        EmailBody body = greeting(user)
                .line("Bạn đã vắng mặt " + noShowCount + " lần trong 90 ngày gần nhất ở các sự kiện miễn phí.")
                .line("Tài khoản tạm khóa đăng ký sự kiện miễn phí đến ngày " + TimeUtils.date(until)
                        + ". Vé đã có và sự kiện có phí không bị ảnh hưởng.");
        publish("EM-11", reg, "Tạm khóa đăng ký sự kiện miễn phí", body, false);
    }

    /** EM-12. */
    public void passwordReset(User user, String rawToken) {
        EmailBody body = greeting(user)
                .line("Chúng tôi nhận được yêu cầu đặt lại mật khẩu. Link dùng được 1 lần, hết hạn sau 60 phút.")
                .link("Đặt lại mật khẩu", appProperties.getFrontendUrl() + "/reset-password/" + rawToken)
                .line("Nếu bạn không yêu cầu, hãy bỏ qua email này.");
        publisher.publishEvent(new EmailMessage("EM-12", user.getEmail(), null, null, EmailMessage.ONCE,
                "Đặt lại mật khẩu EventHub", body.text(), body.html(), null));
    }

    private void publish(String type, Registration reg, String subject, EmailBody body, boolean withQr) {
        publisher.publishEvent(message(type, reg, EmailMessage.ONCE, subject, body, withQr));
    }

    private static EmailMessage message(String type, Registration reg, String mark, String subject,
                                        EmailBody body, boolean withQr) {
        return new EmailMessage(type, reg.getUser().getEmail(), reg.getId(), reg.getEvent().getId(), mark,
                subject, body.text(), body.html(), withQr ? reg.getQrToken() : null);
    }

    private static EmailBody greeting(User user) {
        return new EmailBody().line("Chào " + user.getFullName() + ",");
    }

    private void eventRows(EmailBody body, Event event) {
        EventPlan plan = EventPlan.of(event);
        body.row("Thời gian", plan.time()).row(
                event.getFormat() == EventFormat.ONLINE ? "Link tham gia" : "Địa điểm", plan.place());
    }

    private void ticketRows(EmailBody body, Registration reg) {
        body.row("Mã vé", reg.getCode()).qr()
                .link("Xem vé", appProperties.getFrontendUrl() + "/my-tickets/" + reg.getCode());
    }

    private void paymentRows(EmailBody body, Registration reg) {
        PaymentInfoVO info = settingsService.paymentInfo();
        body.row("Mã đăng ký", reg.getCode())
                .row("Số tiền", MoneyUtils.format(reg.getAmountDue()))
                .row("Thanh toán trước", TimeUtils.full(reg.getHoldExpiresAt()))
                .line("Cách nộp tiền: tiền mặt tại quầy thu ngân, hoặc chuyển khoản theo thông tin dưới đây.")
                .row("Ngân hàng", info.getBankName())
                .row("Số tài khoản", info.getAccountNo())
                .row("Chủ tài khoản", info.getAccountName())
                .row("Nội dung chuyển khoản", reg.getCode());
    }

    /** Thời gian và địa điểm tại một thời điểm, để so sánh trước và sau khi sửa. */
    public record EventPlan(Instant startAt, Instant endAt, String place) {

        public static EventPlan of(Event event) {
            return new EventPlan(event.getStartAt(), event.getEndAt(),
                    event.getFormat() == EventFormat.ONLINE ? event.getOnlineLink() : event.getLocation());
        }

        String time() {
            return TimeUtils.full(startAt) + " – " + TimeUtils.full(endAt);
        }
    }
}
