package vn.toan.hotel.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.toan.hotel.auth.domain.Account;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByEmail(String email);

    Optional<Account> findByPhone(String phone);
}
