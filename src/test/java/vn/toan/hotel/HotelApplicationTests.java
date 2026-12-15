package vn.toan.hotel;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Kiem tra ung dung khoi dong duoc voi MySQL that:
 * Flyway chay het migration, Hibernate validate entity khop schema.
 * Test nay do = migration hoac entity dang sai.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class HotelApplicationTests {

    @Test
    void contextLoads() {
    }
}
