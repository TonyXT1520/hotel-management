package vn.toan.hotel.common.audit;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import java.time.Clock;

@Configuration
// Advisor transaction bọc NGOÀI AuditAspect (@Order(LOWEST_PRECEDENCE - 50)): aspect chạy trong tx.
// proxyTargetClass = true: proxy CGLIB cho cả service không có interface.
@EnableTransactionManagement(order = Ordered.LOWEST_PRECEDENCE - 100, proxyTargetClass = true)
public class AuditConfig {

    /** Đồng hồ UTC; test thay bằng Clock cố định. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
