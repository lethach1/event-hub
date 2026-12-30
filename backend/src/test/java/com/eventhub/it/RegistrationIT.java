package com.eventhub.it;

import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.user.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class RegistrationIT extends IntegrationTestBase {

    @Test
    void freeEventIsConfirmedAtOnceAndEmailed() throws Exception {
        Event event = event(0, 10);
        Response res = post("/events/" + event.getId() + "/registrations", attendee(), null).ok();
        assertThat(res.code()).isEqualTo("MSG-13");
        assertThat(res.data().path("status").asText()).isEqualTo("CONFIRMED");
        assertThat(res.data().path("qrToken").asText()).isNotBlank();
        await().untilAsserted(() -> assertThat(emails.ofType("EM-01")).hasSize(1)
                .allSatisfy(m -> assertThat(m.qrPayload()).isEqualTo(res.data().path("qrToken").asText())));
    }

    @Test
    void paidEventHoldsSeatUntilHoldLimitOrStart() throws Exception {
        Event normal = event(100_000, 10);
        Event soon = event(100_000, 10, e -> {
            e.setStartAt(clock.instant().plus(5, ChronoUnit.HOURS));
            e.setEndAt(clock.instant().plus(6, ChronoUnit.HOURS));
            e.setRegisterCloseAt(e.getStartAt());
        });
        User user = attendee();
        Response res = post("/events/" + normal.getId() + "/registrations", user, null).ok();
        assertThat(res.code()).isEqualTo("MSG-14");
        assertThat(res.data().path("status").asText()).isEqualTo("PENDING_PAYMENT");
        assertThat(res.data().path("qrToken").isNull()).as("chưa thanh toán thì chưa có QR").isTrue();
        assertThat(java.time.OffsetDateTime.parse(res.data().path("holdExpiresAt").asText()).toInstant())
                .isEqualTo(clock.instant().plus(48, ChronoUnit.HOURS));
        JsonNode capped = post("/events/" + soon.getId() + "/registrations", user, null).ok().data();
        assertThat(java.time.OffsetDateTime.parse(capped.path("holdExpiresAt").asText()).toInstant())
                .as("BR-05: không vượt giờ bắt đầu").isEqualTo(soon.getStartAt());
    }

    @Test
    void rejectsDuplicateClosedFullAndBlocked() throws Exception {
        User user = attendee();
        Event open = event(0, 5);
        register(user, open);
        assertThat(post("/events/" + open.getId() + "/registrations", user, null).code()).isEqualTo("MSG-08");

        Event closed = event(0, 5, e -> e.setRegisterCloseAt(clock.instant()));
        Event notOpened = event(0, 5, e -> e.setRegisterOpenAt(clock.instant().plusSeconds(60)));
        Event draft = event(0, 5, e -> e.setStatus(EventStatus.DRAFT));
        for (Event e : List.of(closed, notOpened, draft)) {
            assertThat(post("/events/" + e.getId() + "/registrations", user, null).code()).isEqualTo("MSG-09");
        }

        Event full = event(0, 1, e -> e.setWaitlistEnabled(false));
        register(attendee(), full);
        assertThat(post("/events/" + full.getId() + "/registrations", user, null).code()).isEqualTo("MSG-10");

        User blocked = attendee();
        blocked.setBlockedUntil(LocalDate.now(clock));
        users.save(blocked);
        Response free = post("/events/" + open.getId() + "/registrations", blocked, null);
        assertThat(free.code()).isEqualTo("MSG-11");
        assertThat(free.message()).contains(String.format("%td/%<tm/%<tY", LocalDate.now(clock)));
        Event paid = event(50_000, 5);
        post("/events/" + paid.getId() + "/registrations", blocked, null).ok();
        advance(Duration.ofDays(1));
        post("/events/" + open.getId() + "/registrations", blocked, null).ok();
    }

    @Test
    void cancellingPromotesWaitlistInFifoOrder() throws Exception {
        Event event = event(0, 1);
        User first = attendee();
        User second = attendee();
        User third = attendee();
        String a = register(first, event);
        advance(Duration.ofSeconds(1));
        Response waiting = post("/events/" + event.getId() + "/registrations", second, null).ok();
        assertThat(waiting.code()).isEqualTo("MSG-15");
        assertThat(waiting.data().path("waitlistPosition").asInt()).isEqualTo(1);
        advance(Duration.ofSeconds(1));
        String c = register(third, event);
        assertThat(get("/my/registrations/" + c, third).data().path("waitlistPosition").asInt()).isEqualTo(2);

        post("/my/registrations/" + a + "/cancel", first, "{}").ok();
        assertThat(statusOf(a)).isEqualTo("CANCELLED");
        assertThat(statusOf(waiting.data().path("code").asText())).isEqualTo("CONFIRMED");
        assertThat(statusOf(c)).isEqualTo("WAITLISTED");
        await().untilAsserted(() -> assertThat(emails.ofType("EM-05")).hasSize(1));
    }

    @Test
    void cancellingPaidTicketFreesSeatImmediately() throws Exception {
        Event event = event(100_000, 1);
        User payer = attendee();
        String paid = register(payer, event);
        pay(paid).ok();
        String waiting = register(attendee(), event);
        assertThat(statusOf(waiting)).isEqualTo("WAITLISTED");
        post("/my/registrations/" + paid + "/cancel", payer, "{}").ok();
        assertThat(statusOf(paid)).isEqualTo("REFUND_PENDING");
        assertThat(statusOf(waiting)).as("UC-10: nhả chỗ ngay, không đợi hoàn tiền").isEqualTo("PENDING_PAYMENT");
        assertThat(post("/events/" + event.getId() + "/registrations", payer, null).code())
                .as("BR-02: RefundPending vẫn là lượt còn hiệu lực").isEqualTo("MSG-08");
    }

    @Test
    void selfCancelDeadlineDoesNotApplyToWaitlist() throws Exception {
        Event event = event(0, 1, e -> e.setSelfCancelBeforeHours(24));
        User holder = attendee();
        User waiting = attendee();
        String ticket = register(holder, event);
        String queued = register(waiting, event);
        goTo(event.getStartAt().minus(23, ChronoUnit.HOURS));
        assertThat(post("/my/registrations/" + ticket + "/cancel", holder, "{}").code()).isEqualTo("MSG-12");
        post("/my/registrations/" + queued + "/leave-waitlist", waiting, null).ok();
        assertThat(statusOf(queued)).isEqualTo("CANCELLED");
    }

    @Test
    void ticketsOfOthersLookNonExistent() throws Exception {
        String code = register(attendee(), event(0, 5));
        User other = attendee();
        assertThat(get("/my/registrations/" + code, other).status()).isEqualTo(404);
        assertThat(post("/my/registrations/" + code + "/cancel", other, "{}").status()).isEqualTo(404);
        assertThat(statusOf(code)).isEqualTo("CONFIRMED");
    }

    @Test
    void tabsAreFilteredByServer() throws Exception {
        User user = attendee();
        String active = register(user, event(0, 5));
        String cancelled = register(user, event(0, 5));
        post("/my/registrations/" + cancelled + "/cancel", user, "{}").ok();
        JsonNode current = get("/my/registrations?group=ACTIVE", user).ok().data();
        JsonNode history = get("/my/registrations?group=HISTORY", user).ok().data();
        assertThat(current.path("totalElements").asInt()).isEqualTo(1);
        assertThat(current.path("items").get(0).path("code").asText()).isEqualTo(active);
        assertThat(history.path("items").get(0).path("code").asText()).isEqualTo(cancelled);
    }

    /** NFR-04. Trước khi sửa: sức chứa 3 nhưng 11–12 vé được xác nhận. */
    @Test
    void neverOversellsUnderConcurrency() throws Exception {
        for (int round = 0; round < 3; round++) {
            Event event = event(0, 3);
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                User user = attendee();
                tasks.add(() -> post("/events/" + event.getId() + "/registrations", user, null).status());
            }
            assertThat(concurrently(tasks)).containsOnly(200);
            assertThat(count("SELECT COUNT(*) FROM registrations WHERE event_id=? AND status='CONFIRMED'",
                    event.getId())).isEqualTo(3);
            assertThat(count("SELECT COUNT(*) FROM registrations WHERE event_id=? AND status='WAITLISTED'",
                    event.getId())).isEqualTo(17);
        }
    }

    @Test
    void sameUserCannotRegisterTwiceConcurrently() throws Exception {
        Event event = event(0, 10);
        User user = attendee();
        Callable<String> task = () -> post("/events/" + event.getId() + "/registrations", user, null).code();
        List<String> codes = concurrently(List.of(task, task, task, task, task));
        assertThat(codes).containsOnlyOnce("MSG-13");
        assertThat(codes.stream().filter("MSG-08"::equals)).hasSize(4);
    }

    /** Hủy vé và đăng ký mới cùng lúc: không deadlock, không vượt sức chứa. */
    @Test
    void concurrentCancelAndRegisterStayConsistent() throws Exception {
        Event event = event(0, 5);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            User holder = attendee();
            String code = register(holder, event);
            tasks.add(() -> post("/my/registrations/" + code + "/cancel", holder, "{}").status());
        }
        for (int i = 0; i < 10; i++) {
            User user = attendee();
            tasks.add(() -> post("/events/" + event.getId() + "/registrations", user, null).status());
        }
        assertThat(concurrently(tasks)).containsOnly(200);
        assertThat(count("SELECT COUNT(*) FROM registrations WHERE event_id=? AND status='CONFIRMED'", event.getId()))
                .isEqualTo(5);
    }
}
