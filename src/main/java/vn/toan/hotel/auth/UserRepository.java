package vn.toan.hotel.auth;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.toan.hotel.auth.domain.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    /** Một nơi làm việc đang ACTIVE của một account. */
    interface Workplace {
        Long getUserId();

        Long getHotelId();

        String getHotelName();
    }

    @Query(value = """
            SELECT u.id AS userId, u.hotel_id AS hotelId, h.name AS hotelName
            FROM users u
            JOIN hotels h ON h.id = u.hotel_id
            WHERE u.account_id = :accountId AND u.status = 'ACTIVE'
            ORDER BY h.name, u.hotel_id
            """, nativeQuery = true)
    List<Workplace> findActiveWorkplaces(@Param("accountId") Long accountId);

    /** Nạp roles cùng lúc (open-in-view=false nên không thể để lazy). */
    @EntityGraph(attributePaths = "roles")
    Optional<User> findWithRolesById(Long id);
}
