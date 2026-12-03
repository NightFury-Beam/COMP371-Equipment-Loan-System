package comp371.equipment.persistence.mongo;
import comp371.equipment.domain.*;
import comp371.equipment.repository.StudentRepository;
import com.mongodb.client.*;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import java.util.*;
import static com.mongodb.client.model.Filters.eq;
public final class MongoStudentRepository implements StudentRepository {
    private final MongoCollection<Document> collection;
    private final ClientSession session;
    public MongoStudentRepository(MongoCollection<Document> collection, ClientSession session) {
        this.collection = collection; this.session = session;
    }
    public Optional<Student> findById(String id) {
        return Optional.ofNullable(collection.find(session, eq("_id", id)).first()).map(this::fromDocument);
    }
    public List<Student> findAll() {
        return collection.find(session).map(this::fromDocument).into(new ArrayList<>());
    }
    public void save(Student v) {
        Document doc = new Document("_id", v.id()).append("name", v.name()).append("active", v.active());
        collection.replaceOne(session, eq("_id", v.id()), doc, new ReplaceOptions().upsert(true));
    }
    private Student fromDocument(Document d) { return new Student(d.getString("_id"), d.getString("name"), d.getBoolean("active")); }

}
