package vn.toan.hotel.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import vn.toan.hotel.AbstractIntegrationTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Log (kể cả khi bật DEBUG cho Spring web/security) không được chứa mật khẩu hay token. */
@ExtendWith(OutputCaptureExtension.class)
class AuthLoggingIntegrationTest extends AbstractIntegrationTest {

    private static final String SECRET_PASSWORD = "Sup3r-Secret-Pw-9137";
    private static final String WRONG_PASSWORD = "Wr0ng-Guess-Pw-4821";
    private static final String[] NOISY_LOGGERS = {"org.springframework.web", "org.springframework.security"};

    @Autowired
    private LoggingSystem loggingSystem;

    @AfterEach
    void restoreLogLevels() {
        for (String logger : NOISY_LOGGERS) {
            loggingSystem.setLogLevel(logger, null);
        }
    }

    @Test
    void successfulLoginAndMeCallDoNotLogPasswordOrToken(CapturedOutput output) throws Exception {
        enableDebugLogging();
        String email = uniqueEmail();
        createUser(createHotel("Khach san A"), createAccount(email, null, SECRET_PASSWORD, "ACTIVE"),
                "ACTIVE", "RECEPTIONIST");

        String token = accessToken(email, SECRET_PASSWORD, null);
        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());

        assertThat(output.getAll())
                .contains("/api/me")                       // chắc chắn có log để kiểm tra, không phải log rỗng
                .doesNotContain(SECRET_PASSWORD)
                .doesNotContain(token);
    }

    @Test
    void failedLoginDoesNotLogThePasswordTyped(CapturedOutput output) throws Exception {
        enableDebugLogging();
        String email = uniqueEmail();
        createUser(createHotel("Khach san A"), createAccount(email, null, SECRET_PASSWORD, "ACTIVE"),
                "ACTIVE", "RECEPTIONIST");

        login(email, WRONG_PASSWORD, null).andExpect(status().isUnauthorized());

        assertThat(output.getAll())
                .doesNotContain(WRONG_PASSWORD)
                .doesNotContain(SECRET_PASSWORD);
    }

    @Test
    void malformedJsonAtDefaultLevelDoesNotLogThePasswordTyped(CapturedOutput output) throws Exception {
        // Thiếu ngoặc kép: thông báo lỗi của Jackson sẽ chứa nguyên mật khẩu nếu ai đó log nó.
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"a@b.vn\",\"password\": " + SECRET_PASSWORD + "}"))
                .andExpect(status().isBadRequest());

        assertThat(output.getAll()).doesNotContain(SECRET_PASSWORD);
    }

    private void enableDebugLogging() {
        for (String logger : NOISY_LOGGERS) {
            loggingSystem.setLogLevel(logger, LogLevel.DEBUG);
        }
    }
}
