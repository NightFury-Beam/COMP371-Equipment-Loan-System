package comp371.equipment.repository;
import comp371.equipment.domain.Student;
import java.util.List;
import java.util.Optional;
public interface StudentRepository {
    Optional<Student> findById(String id);
    List<Student> findAll();
    void save(Student value);
}
