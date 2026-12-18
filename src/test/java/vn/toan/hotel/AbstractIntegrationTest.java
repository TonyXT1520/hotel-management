package vn.toan.hotel;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Nền cho integration test: MySQL thật (Testcontainers) + MockMvc đi qua đủ Spring Security filter chain.
 *
 * Cố ý KHÔNG @Transactional: open-in-view=false, test chạy trong transaction sẽ che mất
 * LazyInitializationException. Mỗi test tự tạo dữ liệu riêng (email/SĐT/khách sạn không trùng nhau)
 * và dọn đúng những dòng đã tạo trong @AfterEach.
 *
 * Public + cùng package với TestcontainersConfiguration (package-private) để test ở package khác kế thừa được.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIntegrationTest {

    protected static final String PASSWORD = "Correct-Horse-9";

    private static final AtomicLong SEQ = new AtomicLong(10_000_000);
    // Strength 4 cho nhanh; hash vẫn là BCrypt hợp lệ, PasswordEncoder của app kiểm tra được.
    private static final PasswordEncoder TEST_HASHER = new BCryptPasswordEncoder(4);

    @Autowired
    private WebApplicationContext context;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected JwtDecoder jwtDecoder;
    @Autowired
    protected JwtEncoder jwtEncoder;
    @MockitoSpyBean
    protected PasswordEncoder passwordEncoder;

    protected MockMvc mockMvc;

    private final List<Long> userIds = new ArrayList<>();
    private final List<Long> accountIds = new ArrayList<>();
    private final List<Long> hotelIds = new ArrayList<>();

    @BeforeEach
    void buildMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void cleanUpData() {
        // audit_logs có FK tới hotels và users nên phải xóa trước (chỉ dòng của khách sạn test đã tạo).
        hotelIds.forEach(id -> jdbc.update("DELETE FROM audit_logs WHERE hotel_id = ?", id));
        // Thứ tự theo khóa ngoại: user_roles -> users -> accounts -> hotels. Không đụng roles (dữ liệu seed).
        for (Long id : userIds) {
            jdbc.update("DELETE FROM user_roles WHERE user_id = ?", id);
            jdbc.update("DELETE FROM users WHERE id = ?", id);
        }
        accountIds.forEach(id -> jdbc.update("DELETE FROM accounts WHERE id = ?", id));
        hotelIds.forEach(id -> jdbc.update("DELETE FROM hotels WHERE id = ?", id));
        userIds.clear();
        accountIds.clear();
        hotelIds.clear();
    }

    // ---------- Dữ liệu giả ----------

    protected static String uniqueEmail() {
        return "user" + SEQ.incrementAndGet() + "@test.local";
    }

    protected static String uniquePhone() {
        return "09" + String.format("%08d", SEQ.incrementAndGet());
    }

    protected long createHotel(String name) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("INSERT INTO hotels (name) VALUES (?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name + " #" + SEQ.incrementAndGet());
            return ps;
        }, keys);
        long id = keys.getKey().longValue();
        hotelIds.add(id);
        return id;
    }

    /** email hoặc phone có thể null (nhưng không cùng null). */
    protected long createAccount(String email, String phone, String rawPassword, String status) {
        KeyHolder keys = new GeneratedKeyHolder();
        String hash = TEST_HASHER.encode(rawPassword);
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO accounts (email, phone, password_hash, status) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, email);
            ps.setString(2, phone);
            ps.setString(3, hash);
            ps.setString(4, status);
            return ps;
        }, keys);
        long id = keys.getKey().longValue();
        accountIds.add(id);
        return id;
    }

    protected long createUser(long hotelId, long accountId, String status, String... roleCodes) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO users (hotel_id, account_id, full_name, status) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, hotelId);
            ps.setLong(2, accountId);
            ps.setString(3, "Nhan vien gia " + SEQ.incrementAndGet());
            ps.setString(4, status);
            return ps;
        }, keys);
        long userId = keys.getKey().longValue();
        userIds.add(userId);
        for (String code : roleCodes) {
            jdbc.update("INSERT INTO user_roles (user_id, role_id) SELECT ?, id FROM roles WHERE code = ?",
                    userId, code);
        }
        return userId;
    }

    // ---------- Gọi API ----------

    protected ResultActions login(String identifier, String password, Long hotelId) throws Exception {
        String hotel = hotelId == null ? "" : ",\"hotelId\":" + hotelId;
        String body = "{\"identifier\":\"" + identifier + "\",\"password\":\"" + password + "\"" + hotel + "}";
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected String accessToken(String identifier, String password, Long hotelId) throws Exception {
        ResultActions result = login(identifier, password, hotelId).andExpect(status().isOk());
        return JsonPath.read(bodyOf(result), "$.accessToken");
    }

    protected static String bodyOf(ResultActions result) throws Exception {
        // Đọc theo UTF-8: tiếng Việt trong body không bị sai charset mặc định của MockMvc.
        return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
