package comp371.equipment.repository;
import comp371.equipment.domain.EquipmentItem;
import java.util.List;
import java.util.Optional;
public interface EquipmentRepository {
    Optional<EquipmentItem> findById(String id);
    List<EquipmentItem> findAll();
    void save(EquipmentItem value);
}
