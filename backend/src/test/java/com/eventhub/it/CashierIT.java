package com.eventhub.it;

import com.eventhub.event.entity.Event;
import com.eventhub.user.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class CashierIT extends IntegrationTestBase {

    private String today() {
        return LocalDate.now(clock).format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    private Response refund(String code, Object penalty, String reason) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("method", "TRANSFER");
        body.put("penaltyAmount", penalty);
        body.put("penaltyReason", reason);
        return post("/cashier/registrations/" + code + "/confirm-refund", cashier, body);
    }

    private String cancelledPaidTicket(Event event) throws Exception {
        User user = attendee();
        String code = register(user, event);
        pay(code).ok();
        post("/my/registrations/" + code + "/cancel", user, "{}").ok();
        return code;
    }

    @Test
    void paymentCreatesReceiptOnce() throws Exception {
        String code = register(attendee(), event(150_000, 5));
        Response paid = pay(code).ok();
        assertThat(paid.code()).isEqualTo("MSG-23");
        assertThat(paid.data().path("receipt").path("code").asText()).isEqualTo("PT-" + today() + "-0001");
        assertThat(paid.data().path("receipt").path("amount").asLong()).isEqualTo(150_000);
        assertThat(statusOf(code)).isEqualTo("CONFIRMED");
        assertThat(pay(code).code()).isEqualTo("MSG-21");
        await().untilAsserted(() -> assertThat(emails.ofType("EM-03")).hasSize(1));
        assertThat(count("SELECT COUNT(*) FROM audit_logs WHERE action='CONFIRM_PAYMENT'")).isEqualTo(1);
    }

    @Test
    void expiredHoldCannotBePaidEvenBeforeJobRuns() throws Exception {
        String code = register(attendee(), event(150_000, 5));
        clock.advance(java.time.Duration.ofHours(48));
        assertThat(pay(code).code()).isEqualTo("MSG-20");
        runJobs();
        assertThat(statusOf(code)).isEqualTo("EXPIRED");
        assertThat(pay(code).code()).isEqualTo("MSG-20");
    }

    @Test
    void doublePaymentRaceCreatesSingleReceipt() throws Exception {
        String code = register(attendee(), event(150_000, 5));
        Callable<String> task = () -> pay(code).code();
        List<String> codes = concurrently(List.of(task, task, task, task));
        assertThat(codes).containsOnlyOnce("MSG-23");
        assertThat(codes.stream().filter("MSG-21"::equals)).hasSize(3);
        assertThat(count("SELECT COUNT(*) FROM receipts")).isEqualTo(1);
    }

    /** BR-11. Trước khi sửa: các phiếu đầu tiên trong ngày lập cùng lúc có thể trả lỗi 500. */
    @Test
    void firstVouchersOfTheDayAreSequentialUnderConcurrency() throws Exception {
        Event event = event(10_000, 20);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            String code = register(attendee(), event);
            tasks.add(() -> pay(code).status());
        }
        assertThat(concurrently(tasks)).containsOnly(200);
        List<String> codes = jdbc.queryForList("SELECT code FROM receipts ORDER BY code", String.class);
        for (int i = 0; i < 8; i++) {
            assertThat(codes.get(i)).isEqualTo(String.format("PT-%s-%04d", today(), i + 1));
        }
    }

    @Test
    void refundValidatesPenalty() throws Exception {
        String code = cancelledPaidTicket(event(100_000, 5));
        assertThat(refund(code, 100_001, "x").code()).isEqualTo("MSG-22");
        assertThat(refund(code, -1, "x").code()).isEqualTo("MSG-22");
        assertThat(post("/cashier/registrations/" + code + "/confirm-refund", cashier,
                "{\"penaltyAmount\":50000.9,\"penaltyReason\":\"x\",\"method\":\"CASH\"}").code()).isEqualTo("BAD_REQUEST");
        assertThat(refund(code, 20_000, " ").fieldError("penaltyReason")).isEqualTo("Nhập lý do khi có tiền phạt");
        assertThat(count("SELECT COUNT(*) FROM payouts")).isZero();

        Response done = refund(code, 20_000, "Hủy sát giờ").ok();
        assertThat(done.code()).isEqualTo("MSG-24");
        JsonNode payout = done.data().path("payout");
        assertThat(payout.path("code").asText()).isEqualTo("PC-" + today() + "-0001");
        assertThat(payout.path("refundAmount").asLong()).isEqualTo(80_000);
        assertThat(statusOf(code)).isEqualTo("REFUNDED");
        assertThat(refund(code, 0, null).code()).isNotEqualTo("MSG-24");
    }

    /** BR-12: phạt hết số đã thu vẫn phải có phiếu chi 0đ. */
    @Test
    void fullPenaltyStillCreatesZeroPayout() throws Exception {
        String code = cancelledPaidTicket(event(100_000, 5));
        JsonNode payout = refund(code, 100_000, "Hủy sau hạn").ok().data().path("payout");
        assertThat(payout.path("code").asText()).startsWith("PC-");
        assertThat(payout.path("refundAmount").asLong()).isZero();
        assertThat(payout.path("penaltyAmount").asLong()).isEqualTo(100_000);
        assertThat(statusOf(code)).isEqualTo("REFUNDED");
    }

    @Test
    void penaltyIsLockedWhenOrganizerCancelsEvent() throws Exception {
        Event event = event(100_000, 5);
        String code = register(attendee(), event);
        pay(code).ok();
        post("/admin/events/" + event.getId() + "/cancel", admin, "{\"reason\":\"Diễn giả ốm\"}").ok();
        assertThat(get("/cashier/registrations/" + code, cashier).data().path("penaltyLocked").asBoolean()).isTrue();
        assertThat(refund(code, 10_000, "phạt").code()).isEqualTo("PENALTY_LOCKED");
        assertThat(refund(code, 0, null).ok().data().path("payout").path("refundAmount").asLong()).isEqualTo(100_000);
    }

    @Test
    void searchMatchesNameEmailPhoneAndCode() throws Exception {
        User user = attendee();
        user.setFullName("Trần Thị Bích 100%");
        users.save(user);
        String code = register(user, event(100_000, 5));
        register(attendee(), event(100_000, 5));
        for (String q : List.of("bích", "100%", user.getEmail().substring(2), user.getPhone(), code.toLowerCase())) {
            JsonNode data = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                    .get("/api/v1/cashier/registrations").param("q", q), cashier, null).ok().data();
            assertThat(data.path("totalElements").asInt()).as(q).isEqualTo(1);
            assertThat(data.path("items").get(0).path("code").asText()).isEqualTo(code);
        }
        pay(code).ok();
        assertThat(get("/cashier/registrations?q=" + code, cashier).data().path("totalElements").asInt()).isZero();
        assertThat(get("/cashier/registrations?allStatuses=true&q=" + code, cashier)
                .data().path("totalElements").asInt()).isEqualTo(1);
    }

    @Test
    void ledgerTotalsPagingAndAdjustmentNote() throws Exception {
        Event a = event(100_000, 10);
        Event b = event(50_000, 10);
        String refunded = cancelledPaidTicket(a);
        refund(refunded, 30_000, "Hủy muộn").ok();
        pay(register(attendee(), a)).ok();
        pay(register(attendee(), b)).ok();

        JsonNode all = get("/ledger/summary", cashier).ok().data();
        assertThat(all.path("receiptTotal").asLong()).isEqualTo(250_000);
        assertThat(all.path("refundTotal").asLong()).isEqualTo(70_000);
        assertThat(all.path("penaltyTotal").asLong()).isEqualTo(30_000);
        assertThat(all.path("balance").asLong()).isEqualTo(180_000);
        assertThat(get("/ledger/summary?eventId=" + b.getId(), cashier).data().path("balance").asLong())
                .isEqualTo(50_000);

        JsonNode page0 = get("/ledger?size=3", cashier).ok().data();
        JsonNode page1 = get("/ledger?size=3&page=1", cashier).ok().data();
        assertThat(page0.path("totalElements").asInt()).isEqualTo(4);
        assertThat(page0.path("items")).hasSize(3);
        assertThat(page1.path("items")).hasSize(1);
        assertThat(get("/ledger?type=PC", cashier).data().path("totalElements").asInt()).isEqualTo(1);
        String tomorrow = clock.instant().plus(1, ChronoUnit.DAYS).toString();
        assertThat(get("/ledger?from=" + tomorrow, cashier).data().path("totalElements").asInt()).isZero();

        String path = "/ledger/PT-" + today() + "-0001/adjustment-note";
        assertThat(patch(path, cashier, "{\"adjustmentNote\":\"x\"}").status()).isEqualTo(403);
        JsonNode adjusted = patch(path, admin, "{\"adjustmentNote\":\"Ghi nhầm hình thức\"}").ok().data();
        assertThat(adjusted.path("adjustedByName").asText()).isEqualTo(admin.getFullName());
        assertThat(adjusted.path("amount").asLong()).isEqualTo(100_000);
        assertThat(count("SELECT COUNT(*) FROM audit_logs WHERE action='ADJUST_VOUCHER'")).isEqualTo(1);
    }

    @Test
    void adminCanCancelEventWhilePaymentsAreBeingConfirmed() throws Exception {
        for (int round = 0; round < 3; round++) {
            Event event = event(100_000, 4);
            List<String> codes = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                codes.add(register(attendee(), event));
            }
            List<Callable<String>> tasks = new ArrayList<>();
            tasks.add(() -> post("/admin/events/" + event.getId() + "/cancel", admin,
                    "{\"reason\":\"Mất điện\"}").code());
            codes.forEach(code -> tasks.add(() -> pay(code).code()));

            List<String> results = concurrently(tasks);

            assertThat(results.get(0)).as("vòng " + round).isEqualTo("MSG-41");
            for (int i = 0; i < codes.size(); i++) {
                boolean paid = "MSG-23".equals(results.get(i + 1));
                assertThat(results.get(i + 1)).isIn("MSG-23", "NOT_PENDING_PAYMENT");
                assertThat(statusOf(codes.get(i))).isEqualTo(paid ? "REFUND_PENDING" : "CANCELLED");
            }
        }
    }
}
