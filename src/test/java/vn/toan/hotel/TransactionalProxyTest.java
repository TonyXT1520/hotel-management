package vn.toan.hotel;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import java.io.IOException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import({TestcontainersConfiguration.class, TxDemoService.class})
public class TransactionalProxyTest {
    @Autowired
    TxDemoService service;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void inRaLopThatCuaBean() {
        // Không phải TxDemoService, mà là một lớp con do Spring tạo ra
        System.out.println(service.getClass().getName());
    }

    @Test
    void goiTuBenNgoai_thiCoTransaction() {
        assertThat(service.coTransaction()).isTrue();
    }

    @Test
    void tuGoiTrongCungClass_thiKhongCoTransaction() {
        // TODO: gọi service.goiNoiBo() và assert kết quả bạn dự đoán
        assertThat(service.goiNoiBo()).isFalse();
    }

    @Test
    void checkedException_khongRollback() {

        int before = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM hotels",
            Integer.class
        );

        assertThatThrownBy(() -> service.luuHotelVaNemException())
            .isInstanceOf(IOException.class);

        int after = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM hotels",
            Integer.class
        );

        System.out.println("Before: " + before);
        System.out.println("After: " + after);

        assertThat(after).isEqualTo(before + 1);
    }
}
