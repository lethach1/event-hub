package com.eventhub.it;

import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.user.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class EventAdminIT extends IntegrationTestBase {

    private Map<String, Object> form() {
        Instant start = clock.instant().plus(10, ChronoUnit.DAYS);
        Map<String, Object> body = new HashMap<>();
        body.put("title", "Hội thảo thử nghiệm");
        body.put("categoryId", category.getId());
        body.put("format", "OFFLINE");
        body.put("location", "Phòng 101");
        body.put("startAt", start.toString());
        body.put("endAt", start.plus(2, ChronoUnit.HOURS).toString());
        body.put("ticketPrice", 0);
        body.put("capacity", 10);
        return body;
    }

    private Response create(String key, Object value) throws Exception {
        Map<String, Object> body = form();
        body.put(key, value);
        return post("/admin/events", admin, body);
    }

    @Test
    void createValidatesEachField() throws Exception {
        Instant start = clock.instant().plus(10, ChronoUnit.DAYS);
        assertThat(create("title", "abc").fieldError("title")).isNotNull();
        assertThat(create("capacity", 0).fieldError("capacity")).isNotNull();
        assertThat(create("ticketPrice", -1).fieldError("ticketPrice")).isNotNull();
        assertThat(create("holdHours", 169).fieldError("holdHours")).isNotNull();
        assertThat(create("location", " ").fieldError("location")).isEqualTo("Nhập địa điểm cho sự kiện offline");
        assertThat(create("endAt", start.toString()).fieldError("endAt")).isEqualTo("Giờ kết thúc phải sau giờ bắt đầu");
        assertThat(create("registerCloseAt", start.plusSeconds(1).toString()).fieldError("registerCloseAt"))
                .isEqualTo("Hạn đăng ký không được sau giờ bắt đầu");
        assertThat(create("format", "ONLINE").fieldError("onlineLink")).isNotNull();
        assertThat(count("SELECT COUNT(*) FROM events")).isZero();
    }

    @Test
    void draftIsHiddenUntilPublished() throws Exception {
        JsonNode created = post("/admin/events", admin, form()).ok().data();
        long id = created.path("id").asLong();
        assertThat(created.path("status").asText()).isEqualTo("DRAFT");
        assertThat(created.path("noshowPenaltyEnabled").asBoolean()).isTrue();
        assertThat(get("/events/" + id, null).status()).isEqualTo(404);
        post("/admin/events/" + id + "/publish", admin, null).ok();
        JsonNode detail = get("/events/" + id, null).ok().data();
        assertThat(detail.path("registrationOpen").asBoolean()).isTrue();
        assertThat(detail.path("registerCloseAt").asText()).isEqualTo(detail.path("startAt").asText());
        assertThat(get("/home", null).ok().data().path("upcoming")).hasSize(1);
        post("/admin/events/" + id + "/hide", admin, null).ok();
        assertThat(get("/events/" + id, null).status()).isEqualTo(404);
        assertThat(get("/home", null).data().path("upcoming")).isEmpty();
    }

    @Test
    void lockedFieldsAndCapacityAfterRegistration() throws Exception {
        Event event = event(0, 2);
        User first = attendee();
        register(first, event);
        register(attendee(), event);
        String waiting = register(attendee(), event);
        String path = "/admin/events/" + event.getId();
        assertThat(put(path, admin, "{\"ticketPrice\":1000}").fieldError("ticketPrice")).isNotNull();
        assertThat(put(path, admin, "{\"format\":\"ONLINE\"}").fieldError("format")).isNotNull();
        assertThat(put(path, admin, "{\"capacity\":1}").fieldError("capacity"))
                .isEqualTo("Sức chứa không được nhỏ hơn số chỗ đã đăng ký là 2");
        put(path, admin, "{\"capacity\":3}").ok();
        assertThat(statusOf(waiting)).as("tăng sức chứa thì đôn ngay").isEqualTo("CONFIRMED");
    }

    @Test
    void changingTimeNotifiesAndShiftsDefaults() throws Exception {
        Event event = event(100_000, 5);
        register(attendee(), event);
        Instant newStart = clock.instant().plus(20, ChronoUnit.HOURS);
        put("/admin/events/" + event.getId(), admin, Map.of("startAt", newStart.toString(),
                "endAt", newStart.plus(1, ChronoUnit.HOURS).toString())).ok();
        Event saved = events.findById(event.getId()).orElseThrow();
        assertThat(saved.getRegisterCloseAt()).isEqualTo(newStart);
        assertThat(count("SELECT COUNT(*) FROM registrations r JOIN events e ON e.id=r.event_id "
                + "WHERE r.hold_expires_at > e.start_at")).as("BR-05").isZero();
        await().untilAsserted(() -> assertThat(emails.ofType("EM-09")).hasSize(1));
        put("/admin/events/" + event.getId(), admin, "{\"title\":\"Đổi mỗi tiêu đề\"}").ok();
        Thread.sleep(300);
        assertThat(emails.ofType("EM-09")).as("chỉ gửi khi đổi giờ hoặc địa điểm").hasSize(1);
    }

    @Test
    void explicitNullClearsOptionalFieldOnly() throws Exception {
        Event event = event(0, 5, e -> e.setReminderHours2(3));
        put("/admin/events/" + event.getId(), admin, "{\"title\":\"Tiêu đề khác\"}").ok();
        assertThat(events.findById(event.getId()).orElseThrow().getReminderHours2()).isEqualTo(3);
        put("/admin/events/" + event.getId(), admin, "{\"reminderHours2\":null}").ok();
        assertThat(events.findById(event.getId()).orElseThrow().getReminderHours2()).isNull();
    }

    @Test
    void cancelEventHandlesEveryRegistration() throws Exception {
        Event event = event(100_000, 2);
        String paid = register(attendee(), event);
        pay(paid).ok();
        String pending = register(attendee(), event);
        String waiting = register(attendee(), event);
        JsonNode summary = get("/admin/events/" + event.getId() + "/cancel-summary", admin).ok().data();
        assertThat(summary.path("paidTickets").asInt()).isEqualTo(1);
        assertThat(summary.path("refundTotal").asLong()).isEqualTo(100_000);
        assertThat(summary.path("otherRegistrations").asInt()).isEqualTo(2);

        assertThat(post("/admin/events/" + event.getId() + "/cancel", admin, "{\"reason\":\"x\"}")
                .fieldError("reason")).isNotNull();
        Response done = post("/admin/events/" + event.getId() + "/cancel", admin, "{\"reason\":\"Bão lớn\"}").ok();
        assertThat(done.code()).isEqualTo("MSG-41");
        assertThat(statusOf(paid)).isEqualTo("REFUND_PENDING");
        assertThat(statusOf(pending)).isEqualTo("CANCELLED");
        assertThat(statusOf(waiting)).isEqualTo("CANCELLED");
        await().untilAsserted(() -> assertThat(emails.ofType("EM-08")).hasSize(3));
    }

    /** Hủy trước giờ bắt đầu khi đã mở check-in: vé có phí đã check-in vẫn được hoàn đủ và nhận email. */
    @Test
    void cancelEventRefundsPaidTicketsAlreadyCheckedIn() throws Exception {
        Event event = event(100_000, 5);
        User guest = attendee();
        String checkedIn = register(guest, event);
        pay(checkedIn).ok();
        String confirmed = register(attendee(), event);
        pay(confirmed).ok();
        goTo(event.getStartAt().minus(30, ChronoUnit.MINUTES));
        checkIn(event, checkedIn);
        assertThat(post("/my/registrations/" + checkedIn + "/cancel", guest, "{}").code())
                .as("khách đã check-in không tự hủy được").isEqualTo("REGISTRATION_INVALID_STATE");
        assertThat(statusOf(checkedIn)).isEqualTo("CHECKED_IN");

        JsonNode summary = get("/admin/events/" + event.getId() + "/cancel-summary", admin).ok().data();
        assertThat(summary.path("paidTickets").asInt()).isEqualTo(2);
        assertThat(summary.path("refundTotal").asLong()).isEqualTo(200_000);
        assertThat(summary.path("otherRegistrations").asInt()).isZero();

        post("/admin/events/" + event.getId() + "/cancel", admin, "{\"reason\":\"Mất điện\"}").ok();
        assertThat(statusOf(checkedIn)).isEqualTo("REFUND_PENDING");
        assertThat(statusOf(confirmed)).isEqualTo("REFUND_PENDING");
        await().untilAsserted(() -> assertThat(emails.ofType("EM-08")).hasSize(2)
                .allSatisfy(mail -> assertThat(mail.text()).contains("hoàn đủ")));

        String refund = "/cashier/registrations/" + checkedIn + "/confirm-refund";
        assertThat(post(refund, cashier, "{\"penaltyAmount\":1000,\"penaltyReason\":\"x\",\"method\":\"CASH\"}").code())
                .isEqualTo("PENALTY_LOCKED");
        assertThat(post(refund, cashier, "{\"penaltyAmount\":0,\"method\":\"CASH\"}").ok()
                .data().path("payout").path("refundAmount").asLong()).isEqualTo(100_000);
        assertThat(statusOf(checkedIn)).isEqualTo("REFUNDED");
    }

    @Test
    void cancelEventCancelsAndEmailsFreeTicketsAlreadyCheckedIn() throws Exception {
        Event event = event(0, 5);
        User guest = attendee();
        String code = register(guest, event);
        goTo(event.getStartAt().minus(30, ChronoUnit.MINUTES));
        checkIn(event, code);
        assertThat(post("/my/registrations/" + code + "/cancel", guest, "{}").code())
                .as("khách đã check-in không tự hủy được").isEqualTo("REGISTRATION_INVALID_STATE");

        JsonNode summary = get("/admin/events/" + event.getId() + "/cancel-summary", admin).ok().data();
        assertThat(summary.path("paidTickets").asInt()).isZero();
        assertThat(summary.path("otherRegistrations").asInt()).isEqualTo(1);

        post("/admin/events/" + event.getId() + "/cancel", admin, "{\"reason\":\"Mất điện\"}").ok();
        assertThat(statusOf(code)).isEqualTo("CANCELLED");
        await().untilAsserted(() -> assertThat(emails.ofType("EM-08")).hasSize(1)
                .allSatisfy(mail -> assertThat(mail.text()).contains("Mất điện").doesNotContain("hoàn đủ")));
        assertThat(get("/my/registrations/" + code, guest).ok().data().path("status").asText()).isEqualTo("CANCELLED");
    }

    private void checkIn(Event event, String code) throws Exception {
        post("/checkin/events/" + event.getId() + "/scan", staff, Map.of("code", code)).ok();
        assertThat(statusOf(code)).isEqualTo("CHECKED_IN");
    }

    @Test
    void cloneLeavesTimesBlankAndCannotBePublished() throws Exception {
        Event event = event(0, 5);
        JsonNode copy = post("/admin/events/" + event.getId() + "/clone", admin, null).ok().data();
        assertThat(copy.path("title").asText()).startsWith("Bản sao - ");
        assertThat(copy.path("status").asText()).isEqualTo("DRAFT");
        assertThat(copy.path("startAt").isNull()).isTrue();
        assertThat(copy.path("registerOpenAt").isNull()).isTrue();
        long id = copy.path("id").asLong();
        assertThat(post("/admin/events/" + id + "/publish", admin, null).fieldError("startAt")).isNotNull();
        get("/admin/events", admin).ok();
        delete("/admin/events/" + id, admin).ok();
    }

    @Test
    void deleteOnlyDraftWithoutRegistrations() throws Exception {
        Event event = event(0, 5);
        assertThat(delete("/admin/events/" + event.getId(), admin).code()).isEqualTo("EVENT_INVALID_STATE");
        register(attendee(), event);
        assertThat(delete("/admin/events/" + event.getId(), admin).code()).isEqualTo("MSG-40");
    }

    @Test
    void publicSearchFilterAndOrder() throws Exception {
        Event later = event(0, 1, e -> e.setTitle("Đêm nhạc 50% Acoustic"));
        Event sooner = event(0, 5, e -> {
            e.setStartAt(e.getStartAt().minus(1, ChronoUnit.DAYS));
            e.setRegisterCloseAt(e.getStartAt());
        });
        Event ended = event(0, 5, e -> {
            e.setStatus(EventStatus.COMPLETED);
            e.setStartAt(clock.instant().minus(2, ChronoUnit.DAYS));
            e.setEndAt(clock.instant().minus(1, ChronoUnit.DAYS));
        });
        JsonNode items = get("/events", null).ok().data().path("items");
        assertThat(items).hasSize(3);
        assertThat(items.get(0).path("id").asLong()).isEqualTo(sooner.getId());
        assertThat(items.get(2).path("id").asLong()).isEqualTo(ended.getId());
        for (String q : new String[]{"nhạc", "50%"}) {
            assertThat(call(MockMvcRequestBuilders.get("/api/v1/events").param("q", q), null, null).ok()
                    .data().path("totalElements").asInt()).as(q).isEqualTo(1);
        }
        register(attendee(), later);
        assertThat(get("/events?hasSeats=true", null).data().path("totalElements").asInt()).isEqualTo(2);
        assertThat(get("/events?hasSeats=false", null).data().path("items").get(0).path("id").asLong())
                .isEqualTo(later.getId());
    }

    @Test
    void coverIsCheckedByContent() throws Exception {
        Event event = event(0, 5);
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
        String path = "/api/v1/admin/events/" + event.getId() + "/cover";
        Response fake = call(MockMvcRequestBuilders.multipart(path)
                .file(new MockMultipartFile("file", "a.png", "image/png", "<script>".getBytes())), admin, null);
        assertThat(fake.status()).isEqualTo(400);
        Response big = call(MockMvcRequestBuilders.multipart(path)
                .file(new MockMultipartFile("file", "a.png", "image/png",
                        java.util.Arrays.copyOf(png, 2 * 1024 * 1024 + 1))), admin, null);
        assertThat(big.status()).isEqualTo(400);
        call(MockMvcRequestBuilders.multipart(path)
                .file(new MockMultipartFile("file", "a.html", "text/html", png)), admin, null).ok();
        assertThat(events.findById(event.getId()).orElseThrow().getCoverImage()).endsWith(".png");
    }

    @Test
    void categoryRules() throws Exception {
        event(0, 5);
        assertThat(delete("/admin/categories/" + category.getId(), admin).code()).isEqualTo("MSG-42");
        assertThat(post("/admin/categories", admin, Map.of("name", " " + category.getName() + " "))
                .fieldError("name")).isEqualTo("Tên danh mục đã tồn tại");
        put("/admin/categories/" + category.getId(), admin, "{\"isVisible\":false}").ok();
        assertThat(post("/admin/events", admin, form()).fieldError("categoryId")).isNotNull();
    }
}
