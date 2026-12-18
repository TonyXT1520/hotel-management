package vn.toan.hotel.common.audit;

import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * Cố ý KHÔNG kế thừa JpaRepository/CrudRepository: chỉ có save() và hàm đọc,
 * để code không có cách nào gọi update/delete trên nhật ký.
 * Mọi hàm đọc đều lọc theo hotel_id.
 */
public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog log);

    List<AuditLog> findByHotelIdOrderByIdDesc(Long hotelId);

    List<AuditLog> findByHotelIdAndEntityTypeAndEntityIdOrderByIdDesc(Long hotelId, String entityType, Long entityId);
}
