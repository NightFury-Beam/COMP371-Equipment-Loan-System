package comp371.equipment.repository;
import java.util.function.Supplier;
public interface RepositoryStore extends AutoCloseable {
    StudentRepository students();
    EquipmentRepository equipment();
    LoanRepository loans();
    <T> T transaction(Supplier<T> work);
    default void close() {}
}
