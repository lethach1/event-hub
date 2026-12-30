package com.eventhub.it;

import com.eventhub.user.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class SecurityIT extends IntegrationTestBase {

    private Response login(String email, String password) throws Exception {
        return post("/auth/login", null, Map.of("email", email, "password", password));
    }

    private int meWith(String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getStatus();
    }

    private static String token(Response response) {
        JsonNode data = response.data();
        return data.path("accessToken").asText(data.path("token").asText());
    }

    @Test
    void everyProtectedAreaChecksRole() throws Exception {
        User attendee = attendee();
        record Rule(String path, List<User> allowed) {
        }
        List<Rule> rules = List.of(
                new Rule("/admin/events", List.of(admin)),
                new Rule("/admin/users", List.of(admin)),
                new Rule("/admin/categories", List.of(admin)),
                new Rule("/admin/dashboard", List.of(admin)),
                new Rule("/cashier/registrations", List.of(cashier)),
                new Rule("/cashier/refunds", List.of(cashier)),
                new Rule("/ledger", List.of(cashier, admin)),
                new Rule("/ledger/summary", List.of(cashier, admin)),
                new Rule("/ledger/events", List.of(cashier, admin)),
                new Rule("/checkin/events", List.of(staff)));
        for (Rule rule : rules) {
            assertThat(get(rule.path(), null).status()).as("khách " + rule.path()).isEqualTo(401);
            for (User user : List.of(attendee, cashier, staff, admin)) {
                int status = get(rule.path(), user).status();
                if (rule.allowed().contains(user)) {
                    assertThat(status).as(user.getRole() + " " + rule.path()).isEqualTo(200);
                } else if (user.getRole() != com.eventhub.user.entity.UserRole.ADMIN) {
                    assertThat(status).as(user.getRole() + " " + rule.path()).isEqualTo(403);
                }
            }
        }
    }

    @Test
    void doubleSubmitOfRegistrationReportsDuplicateEmail() throws Exception {
        Map<String, Object> body = Map.of("fullName", "Lê Văn B", "email", "double@test.local",
                "phone", "0912345679", "password", "Matkhau123", "confirmPassword", "Matkhau123");
        java.util.concurrent.Callable<String> task = () -> String.valueOf(post("/auth/register", null, body).code());
        assertThat(concurrently(java.util.List.of(task, task, task)).stream().filter("MSG-02"::equals)).hasSize(2);
    }

    @Test
    void registerRulesAndCannotChooseRole() throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(Map.of("fullName", "Lê Văn A", "email", "New@Test.local",
                "phone", "0912345678", "password", "Matkhau123", "confirmPassword", "Matkhau123", "role", "ADMIN"));
        body.put("password", "aaaaaaaa");
        assertThat(post("/auth/register", null, body).fieldError("password")).isNotNull();
        body.put("password", "Matkhau123");
        post("/auth/register", null, body).ok();
        assertThat(jdbc.queryForObject("SELECT role FROM users WHERE email='new@test.local'", String.class))
                .isEqualTo("ATTENDEE");
        assertThat(post("/auth/register", null, body).code()).isEqualTo("MSG-02");
    }

    @Test
    void lockedAccountLosesAccessImmediately() throws Exception {
        User user = attendee();
        String token = token(login(user.getEmail(), PASSWORD).ok());
        assertThat(meWith(token)).isEqualTo(200);
        patch("/admin/users/" + user.getId() + "/active", admin, "{\"isActive\":false}").ok();
        assertThat(meWith(token)).isEqualTo(401);
        assertThat(login(user.getEmail(), PASSWORD).code()).isEqualTo("MSG-04");
        assertThat(login(user.getEmail(), "Sai12345").code()).as("sai mật khẩu không lộ trạng thái khóa")
                .isEqualTo("MSG-03");
        assertThat(patch("/admin/users/" + admin.getId() + "/active", admin, "{\"isActive\":false}").code())
                .isEqualTo("CANNOT_LOCK_SELF");
    }

    @Test
    void adminCreatesOnlyStaffAccounts() throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(Map.of("fullName", "Nhân viên", "email", "nv@test.local",
                "phone", "0987654321", "password", "Matkhau123"));
        for (String role : List.of("ADMIN", "ATTENDEE")) {
            body.put("role", role);
            assertThat(post("/admin/users", admin, body).fieldError("role")).as(role).isNotNull();
        }
        body.put("role", "CASHIER");
        post("/admin/users", admin, body).ok();
    }

    @Test
    void changingPasswordRevokesOtherSessions() throws Exception {
        User user = attendee();
        String old = token(login(user.getEmail(), PASSWORD).ok());
        Response changed = put("/me/password", user, Map.of("currentPassword", PASSWORD,
                "newPassword", "MatkhauMoi1", "confirmPassword", "MatkhauMoi1")).ok();
        assertThat(meWith(old)).isEqualTo(401);
        assertThat(meWith(token(changed))).isEqualTo(200);
    }

    @Test
    void resetPasswordLinkWorksOnce() throws Exception {
        User user = attendee();
        Response known = post("/auth/forgot-password", null, Map.of("email", user.getEmail())).ok();
        Response unknown = post("/auth/forgot-password", null, Map.of("email", "khongco@test.local")).ok();
        assertThat(known.message()).as("không lộ email có tồn tại").isEqualTo(unknown.message());
        await().untilAsserted(() -> assertThat(emails.ofType("EM-12")).hasSize(1));
        Matcher matcher = Pattern.compile("/reset-password/([^\\s\"&<]+)").matcher(emails.ofType("EM-12").get(0).text());
        assertThat(matcher.find()).isTrue();
        Map<String, Object> body = Map.of("token", matcher.group(1), "newPassword", "MatkhauMoi1",
                "confirmPassword", "MatkhauMoi1");
        post("/auth/reset-password", null, body).ok();
        assertThat(post("/auth/reset-password", null, body).code()).isEqualTo("RESET_TOKEN_INVALID");
        login(user.getEmail(), "MatkhauMoi1").ok();
    }

    @Test
    void clientMistakesAreNotServerErrors() throws Exception {
        assertThat(post("/auth/login", null, "{bad json").status()).isEqualTo(400);
        assertThat(get("/events/abc", null).status()).isEqualTo(400);
        assertThat(get("/khong-co-duong-dan", admin).status()).isEqualTo(404);
        assertThat(delete("/events", admin).status()).isEqualTo(405);
        assertThat(get("/events?format=XYZ", null).status()).isEqualTo(400);
        assertThat(mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                .contentType(MediaType.TEXT_PLAIN).content("x")).andReturn().getResponse().getStatus()).isEqualTo(415);
        assertThat(get("/events?page=-1&size=100000", null).status()).isEqualTo(200);
    }
}
