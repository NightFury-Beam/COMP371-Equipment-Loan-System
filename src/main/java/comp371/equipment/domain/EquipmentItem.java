package comp371.equipment.domain;
import java.util.Objects;
public record EquipmentItem(String id, String name, EquipmentCategory category, boolean available) {
    public EquipmentItem {
        id = Checks.text(id, "Equipment ID"); name = Checks.text(name, "Equipment name");
        Objects.requireNonNull(category, "Category is required");
    }
    public EquipmentItem withAvailability(boolean value) { return new EquipmentItem(id, name, category, value); }
}
