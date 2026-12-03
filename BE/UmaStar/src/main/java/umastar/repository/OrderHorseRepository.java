package umastar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.OrderHorse;
import umastar.enums.OrderStatus;

import java.util.Collection;
import java.util.UUID;

/** Mới chỉ có các truy vấn cần cho quản lý ngựa; sẽ bổ sung khi làm chức năng đơn vận chuyển. */
public interface OrderHorseRepository extends JpaRepository<OrderHorse, UUID> {

    /** Ngựa có nằm trong đơn nào đang ở một trong các trạng thái đã cho không. */
    @Query("select count(oh) > 0 from OrderHorse oh where oh.horse.id = :horseId and oh.order.status in :statuses")
    boolean existsByHorseIdAndOrderStatusIn(@Param("horseId") UUID horseId,
                                            @Param("statuses") Collection<OrderStatus> statuses);

    /** Ngựa đã từng nằm trong bất kỳ đơn nào chưa (mọi trạng thái). */
    boolean existsByHorseId(UUID horseId);
}
