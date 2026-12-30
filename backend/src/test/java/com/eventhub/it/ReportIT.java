package com.eventhub.it;

import com.eventhub.event.entity.Event;
import com.eventhub.user.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReportIT extends IntegrationTestBase {

    private XSSFWorkbook download(String path) throws Exception {
        byte[] body = mvc.perform(MockMvcRequestBuilders.get("/api/v1" + path)
                        .header("Authorization", "Bearer " + jwt.generateToken(admin)))
                .andReturn().getResponse().getContentAsByteArray();
        return new XSSFWorkbook(new ByteArrayInputStream(body));
    }

    @Test
    void completedEventReportFeedbackAndDashboard() throws Exception {
        Event event = event(100_000, 5);
        User present = attendee();
        String attended = register(present, event);
        String absent = register(attendee(), event);
        pay(attended).ok();
        pay(absent).ok();
        assertThat(post("/my/registrations/" + attended + "/feedback", present, "{\"rating\":5}").code())
                .isEqualTo("FEEDBACK_NOT_ALLOWED");
        goTo(event.getStartAt());
        runJobs();
        post("/checkin/events/" + event.getId() + "/scan", staff, "{\"code\":\"" + attended + "\"}").ok();
        goTo(event.getEndAt());
        runJobs();

        assertThat(post("/my/registrations/" + attended + "/feedback", present, "{\"rating\":6}").status())
                .isEqualTo(400);
        post("/my/registrations/" + attended + "/feedback", present, "{\"rating\":4,\"comment\":\"Hay\"}").ok();
        assertThat(post("/my/registrations/" + attended + "/feedback", present, "{\"rating\":5}").code())
                .isEqualTo("FEEDBACK_EXISTS");
        JsonNode review = get("/events/" + event.getId() + "/reviews", null).ok().data().path("items").get(0);
        assertThat(review.path("reviewerName").asText()).isEqualTo(present.getFullName());
        assertThat(review.has("email")).isFalse();
        assertThat(get("/events/" + event.getId(), null).data().path("averageRating").asDouble()).isEqualTo(4);

        JsonNode report = get("/admin/events/" + event.getId() + "/report", admin).ok().data();
        assertThat(report.path("checkInRate").asDouble()).isEqualTo(0.5);
        assertThat(report.path("netRevenue").asLong()).isEqualTo(200_000);
        assertThat(report.path("statusCounts").path("NO_SHOW").asInt()).isEqualTo(1);
        JsonNode dashboard = get("/admin/dashboard", admin).ok().data();
        assertThat(dashboard.path("checkInRate").asDouble()).isEqualTo(0.5);
        assertThat(dashboard.path("receiptTotal").asLong()).isEqualTo(200_000);
        assertThat(get("/admin/dashboard?from=" + clock.instant().plus(1, ChronoUnit.DAYS), admin)
                .data().path("receiptTotal").asLong()).isZero();
        try (XSSFWorkbook book = download("/admin/events/" + event.getId() + "/report/export")) {
            assertThat(book.getSheet("Nhận xét").getRow(1).getCell(2).getStringCellValue()).isEqualTo("Hay");
        }
    }

    @Test
    void feedbackClosesAfterSevenDays() throws Exception {
        Event event = event(0, 5);
        User user = attendee();
        String code = register(user, event);
        goTo(event.getStartAt());
        post("/checkin/events/" + event.getId() + "/scan", staff, "{\"code\":\"" + code + "\"}").ok();
        goTo(event.getEndAt().plus(Duration.ofDays(7)).plusSeconds(1));
        assertThat(post("/my/registrations/" + code + "/feedback", user, "{\"rating\":5}").code())
                .isEqualTo("FEEDBACK_NOT_ALLOWED");
    }

    @Test
    void registrationListAndExportFollowStatusFilter() throws Exception {
        Event event = event(50_000, 5);
        User evil = attendee();
        evil.setFullName("=HYPERLINK(\"http://x\")");
        users.save(evil);
        String paid = register(evil, event);
        pay(paid).ok();
        register(attendee(), event);
        String base = "/admin/events/" + event.getId() + "/registrations";
        JsonNode counts = get(base + "/counts", admin).ok().data();
        assertThat(counts.path("CONFIRMED").asInt()).isEqualTo(1);
        assertThat(counts.path("NO_SHOW").asInt()).isZero();
        JsonNode list = get(base + "?status=CONFIRMED", admin).ok().data();
        assertThat(list.path("totalElements").asInt()).isEqualTo(1);
        assertThat(list.path("items").get(0).path("receiptCode").asText()).startsWith("PT-");
        try (XSSFWorkbook book = download(base + "/export?status=CONFIRMED")) {
            Sheet sheet = book.getSheetAt(0);
            assertThat(sheet.getLastRowNum()).isEqualTo(1);
            List<String> headers = new ArrayList<>();
            sheet.getRow(0).forEach(c -> headers.add(c.getStringCellValue()));
            assertThat(headers).startsWith("Mã đăng ký", "Họ tên", "Email", "Số điện thoại", "Trạng thái");
            Row row = sheet.getRow(1);
            assertThat(row.getCell(0).getStringCellValue()).isEqualTo(paid);
            assertThat(row.getCell(1).getCellType()).isEqualTo(org.apache.poi.ss.usermodel.CellType.STRING);
            assertThat(row.getCell(5).getNumericCellValue()).isEqualTo(50_000);
        }
    }
}
