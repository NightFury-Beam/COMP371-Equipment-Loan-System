package comp371.equipment.repository;
import comp371.equipment.domain.Loan;
import java.util.List;
import java.util.Optional;
public interface LoanRepository {
    Optional<Loan> findById(String id);
    List<Loan> findAll();
    void save(Loan value);
}
