package vn.toan.hotel.common.error;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import vn.toan.hotel.AbstractIntegrationTest;

import java.sql.SQLException;

@ExtendWith(OutputCaptureExtension.class)
public class ErrorHandlingIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void notFound_traVeProblemDetail_khongLoId() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/not-found")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail")
                .value("Không tìm thấy phòng"))
            .andExpect(content().string(
                not(containsString("id=5"))));
    }

    @Test
    void loiBatNgo_tra500_coErrorId_khongLoMessage() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/boom")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errorId").exists())
            .andExpect(content().string(
                not(containsString("bi-mat-123"))));
    }

    private String tokenForUserWithRoles(String... roles)
        throws Exception {

        String email = uniqueEmail();

        createUser(
            createHotel("Khach san A"),
            createAccount(email, null, PASSWORD, "ACTIVE"),
            "ACTIVE",
            roles
        );

        return accessToken(email, PASSWORD, null);
    }

    @Test
    void bodySai_tra400_kemDanhSachLoiTungO() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        String json = """
            {"code": "", "email": "abc", "price": -1}
            """;

        mockMvc.perform(post("/api/test/errors/body")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors.length()").value(3))
            .andExpect(jsonPath("$.errors[*].field",
                containsInAnyOrder("code", "email", "price")));
    }

    @Test
    void thamSoSai_tra400_kemTenThamSo() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/param")
                .param("floor", "0")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors[0].field")
                .value("floor"));
    }

    @Test
    void giaTriTraVeSai_tra500_coErrorId_khongLoMessage()
        throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/return-value")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errorId").exists())
            .andExpect(jsonPath("$.errors").doesNotExist())
            .andExpect(content().string(
                not(containsString("bi-mat-return-value"))))
            .andExpect(result -> {

                assertThat(result.getResolvedException())
                    .isInstanceOf(HandlerMethodValidationException.class);

                HandlerMethodValidationException ex =
                    (HandlerMethodValidationException)
                        result.getResolvedException();

                assertThat(ex.isForReturnValue()).isTrue();
            });

    }

    @Test
    void conflict_tra409_voiCauNghiepVu() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/conflict")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isConflict())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail")
                .value("Mã phòng 101 đã tồn tại"));
    }

    @Test
    void optimisticLock_tra409() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/optimistic-lock")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isConflict())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail")
                .value("Dữ liệu đã bị người khác thay đổi, vui lòng tải lại"));
    }

    @Test
    void trungUnique_tra409_khongLoTenRangBuoc() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/duplicate")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isConflict())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail")
                .value("Dữ liệu đã tồn tại"))
            .andExpect(content().string(
                not(containsString("uk_accounts_email"))))
            .andExpect(content().string(
                not(containsString("dup-"))))
            .andExpect(result -> {

                Exception ex = result.getResolvedException();

                assertThat(ex)
                    .isInstanceOf(
                        DataIntegrityViolationException.class);

                Throwable t = ex;

                while (t != null && !(t instanceof SQLException)) {
                    t = t.getCause();
                }

                assertThat(t)
                    .isInstanceOf(SQLException.class);

                SQLException sqlEx = (SQLException) t;

                assertThat(sqlEx.getErrorCode())
                    .isEqualTo(1062);
            });
    }

    @Test
    void viPhamForeignKey_tra500_coErrorId_khongLoTenRangBuoc()
        throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/fk-violation")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errorId").isNotEmpty())
            .andExpect(jsonPath("$.detail")
                .value("Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau."))
            .andExpect(content().string(
                not(containsString("fk_users_hotel"))))
            .andExpect(content().string(
                not(containsString("Cannot add or update"))));
    }

    @Test
    void trungUnique_logKhongChuaEmail(CapturedOutput output)
        throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/duplicate")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isConflict());

        assertThat(output.getAll())
            .contains("Unique violation on")
            .contains("uk_accounts_email")
            .doesNotContain("dup-");
    }

    @Test
    void trungUnique_rollbackCaInsertDauTien() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        String sql = """
            SELECT COUNT(*)
            FROM accounts
            WHERE email LIKE 'dup-%'
            """;

        Long before = jdbcTemplate.queryForObject(sql, Long.class);

        mockMvc.perform(get("/api/test/errors/duplicate")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isConflict());

        Long after = jdbcTemplate.queryForObject(sql, Long.class);

        assertThat(after).isEqualTo(before);
    }

    @Test
    void khongDuQuyen_tra403_khongPhai500() throws Exception {

        String token = tokenForUserWithRoles("RECEPTIONIST");

        mockMvc.perform(get("/api/test/errors/owner-only")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isForbidden())
            .andExpect(content().contentType(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail")
                .value("Bạn không có quyền thực hiện thao tác này"))
            .andExpect(jsonPath("$.errorId").doesNotExist());
    }

    @Test
    void duQuyen_tra200() throws Exception {

        String token = tokenForUserWithRoles("OWNER");

        mockMvc.perform(get("/api/test/errors/owner-only")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(content().string("ok"));
    }
}
