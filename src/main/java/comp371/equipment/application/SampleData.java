package comp371.equipment.application;
import comp371.equipment.domain.*;
import comp371.equipment.repository.RepositoryStore;
import java.util.List;
public final class SampleData {
    private SampleData() {}
    public static void seed(RepositoryStore store) {
        store.transaction(() -> {
            for (Student s : List.of(new Student("S101", "Mina Patel", true), new Student("S102", "Alex Chen", true),
                                    new Student("S103", "Sam Wilson", false))) {
                if (store.students().findById(s.id()).isEmpty()) store.students().save(s);
            }
            for (EquipmentItem e : List.of(new EquipmentItem("CAM01", "Canon campus camera kit", EquipmentCategory.CAMERA, true),
                    new EquipmentItem("CAM02", "Nikon field camera kit", EquipmentCategory.CAMERA, true),
                    new EquipmentItem("LAP01", "Dell study laptop", EquipmentCategory.LAPTOP, true),
                    new EquipmentItem("LAP02", "Lenovo lab laptop", EquipmentCategory.LAPTOP, true))) {
                if (store.equipment().findById(e.id()).isEmpty()) store.equipment().save(e);
            }
            return null;
        });
    }
}
