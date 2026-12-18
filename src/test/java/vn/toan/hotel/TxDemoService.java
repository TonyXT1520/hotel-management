package vn.toan.hotel;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.jdbc.core.JdbcTemplate;
import java.io.IOException;

public class TxDemoService {
    private final JdbcTemplate jdbcTemplate;

    public TxDemoService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public boolean coTransaction() {
        // Trả về true nếu lúc này đang ở trong một transaction thật
        return TransactionSynchronizationManager.isActualTransactionActive();
    }

    public boolean goiNoiBo() {
        // TODO: gọi coTransaction() ngay trong class này và trả về kết quả
        return this.coTransaction();
    }

    @Transactional
    public void luuHotelVaNemException() throws IOException {

        jdbcTemplate.update(
            "INSERT INTO hotels (name) VALUES (?)",
            "Test Hotel"
        );

        throw new IOException("Checked Exception");
    }
}
