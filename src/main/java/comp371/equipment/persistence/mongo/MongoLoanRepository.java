package comp371.equipment.persistence.mongo;
import comp371.equipment.domain.*;
import comp371.equipment.repository.LoanRepository;
import com.mongodb.client.*;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import java.util.*;
import static com.mongodb.client.model.Filters.eq;
public final class MongoLoanRepository implements LoanRepository {
    private final MongoCollection<Document> collection;
    private final ClientSession session;
    public MongoLoanRepository(MongoCollection<Document> collection, ClientSession session) {
        this.collection = collection; this.session = session;
    }
    public Optional<Loan> findById(String id) {
        return Optional.ofNullable(collection.find(session, eq("_id", id)).first()).map(this::fromDocument);
    }
    public List<Loan> findAll() {
        return collection.find(session).map(this::fromDocument).into(new ArrayList<>());
    }
    public void save(Loan v) {
        Document doc = new Document("_id", v.id()).append("studentId", v.studentId()).append("equipmentId", v.equipmentId())
            .append("status", v.status().name()).append("requestedOn", date(v.requestedOn()))
            .append("checkedOutOn", date(v.checkedOutOn())).append("dueOn", date(v.dueOn()))
            .append("returnedOn", date(v.returnedOn())).append("lateReturn", v.lateReturn()).append("decisionNote", v.decisionNote());
        collection.replaceOne(session, eq("_id", v.id()), doc, new ReplaceOptions().upsert(true));
    }
    private Loan fromDocument(Document d) { return new Loan(d.getString("_id"), d.getString("studentId"), d.getString("equipmentId"),
            LoanStatus.valueOf(d.getString("status")), parse(d, "requestedOn"), parse(d, "checkedOutOn"),
            parse(d, "dueOn"), parse(d, "returnedOn"), d.getBoolean("lateReturn"), d.getString("decisionNote")); }
    private static String date(java.time.LocalDate date) { return date == null ? null : date.toString(); }
    private static java.time.LocalDate parse(Document d, String key) {
        String value = d.getString(key); return value == null ? null : java.time.LocalDate.parse(value);
    }
}
