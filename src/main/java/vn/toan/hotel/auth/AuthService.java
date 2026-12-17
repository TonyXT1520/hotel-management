package vn.toan.hotel.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import vn.toan.hotel.auth.UserRepository.Workplace;
import vn.toan.hotel.auth.domain.Account;
import vn.toan.hotel.auth.domain.AccountStatus;
import vn.toan.hotel.auth.domain.Role;
import vn.toan.hotel.auth.domain.User;
import vn.toan.hotel.auth.dto.HotelOption;
import vn.toan.hotel.auth.dto.LoginRequest;
import vn.toan.hotel.auth.dto.LoginResponse;

import java.util.List;
import java.util.Optional;

/**
 * Luồng đăng nhập. Cố ý KHÔNG đặt @Transactional: không giữ kết nối DB trong lúc BCrypt chạy.
 */
@Service
public class AuthService {

    private final AccountRepository accounts;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    /** Hash giả để khi không có tài khoản vẫn tốn một lần BCrypt, thời gian phản hồi như nhau. */
    private final String dummyHash;

    public AuthService(AccountRepository accounts, UserRepository users,
                       PasswordEncoder passwordEncoder, TokenService tokens) {
        this.accounts = accounts;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.dummyHash = passwordEncoder.encode("dummy-password-never-matches");
    }

    public LoginResponse login(LoginRequest request) {
        LoginIdentifier id = LoginIdentifier.parse(request.identifier());
        Optional<Account> found = id.email()
                ? accounts.findByEmail(id.value())
                : accounts.findByPhone(id.value());

        // Luôn chạy BCrypt đúng một lần, kể cả khi không có tài khoản.
        String hash = found.map(Account::getPasswordHash).orElse(dummyHash);
        boolean passwordOk = passwordEncoder.matches(request.password(), hash);

        if (found.isEmpty() || !passwordOk || found.get().getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidCredentialsException();
        }

        List<Workplace> workplaces = users.findActiveWorkplaces(found.get().getId());
        Workplace chosen = chooseWorkplace(workplaces, request.hotelId());

        User user = users.findWithRolesById(chosen.getUserId())
                .orElseThrow(InvalidCredentialsException::new);
        List<String> roles = user.getRoles().stream().map(Role::getCode).sorted().toList();

        String token = tokens.issue(user.getId(), user.getHotelId(), roles);
        return LoginResponse.bearer(token, TokenService.ACCESS_TOKEN_TTL.toSeconds());
    }

    private Workplace chooseWorkplace(List<Workplace> workplaces, Long requestedHotelId) {
        if (workplaces.isEmpty()) {
            throw new InvalidCredentialsException();
        }
        if (requestedHotelId != null) {
            return workplaces.stream()
                    .filter(w -> w.getHotelId().equals(requestedHotelId))
                    .findFirst()
                    .orElseThrow(InvalidCredentialsException::new);
        }
        if (workplaces.size() == 1) {
            return workplaces.get(0);
        }
        throw new HotelSelectionRequiredException(workplaces.stream()
                .map(w -> new HotelOption(w.getHotelId(), w.getHotelName()))
                .toList());
    }
}
