package vn.toan.hotel.common.audit;

import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/** Nhật ký chỉ thêm: repository không được có đường nào để sửa hoặc xóa. */
class AuditLogRepositoryShapeTest {

    @Test
    void extendsOnlyMarkerRepositoryNotCrudOrJpaRepository() {
        assertThat(AuditLogRepository.class.getInterfaces()).containsExactly(Repository.class);
    }

    @Test
    void declaresOnlySaveAndFindMethods() {
        assertThat(Arrays.stream(AuditLogRepository.class.getMethods()).map(Method::getName))
                .allMatch(name -> name.equals("save") || name.startsWith("findBy"));
    }

    @Test
    void entityIsImmutable() {
        assertThat(AuditLog.class.isAnnotationPresent(org.hibernate.annotations.Immutable.class)).isTrue();
        assertThat(Arrays.stream(AuditLog.class.getMethods()).map(Method::getName))
                .noneMatch(name -> name.startsWith("set"));
    }
}
