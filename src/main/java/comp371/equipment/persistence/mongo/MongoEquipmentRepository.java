package comp371.equipment.persistence.mongo;
import comp371.equipment.domain.*;
import comp371.equipment.repository.EquipmentRepository;
import com.mongodb.client.*;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import java.util.*;
import static com.mongodb.client.model.Filters.eq;
public final class MongoEquipmentRepository implements EquipmentRepository {
    private final MongoCollection<Document> collection;
    private final ClientSession session;
    public MongoEquipmentRepository(MongoCollection<Document> collection, ClientSession session) {
        this.collection = collection; this.session = session;
    }
    public Optional<EquipmentItem> findById(String id) {
        return Optional.ofNullable(collection.find(session, eq("_id", id)).first()).map(this::fromDocument);
    }
    public List<EquipmentItem> findAll() {
        return collection.find(session).map(this::fromDocument).into(new ArrayList<>());
    }
    public void save(EquipmentItem v) {
        Document doc = new Document("_id", v.id()).append("name", v.name()).append("category", v.category().name()).append("available", v.available());
        collection.replaceOne(session, eq("_id", v.id()), doc, new ReplaceOptions().upsert(true));
    }
    private EquipmentItem fromDocument(Document d) { return new EquipmentItem(d.getString("_id"), d.getString("name"), EquipmentCategory.valueOf(d.getString("category")), d.getBoolean("available")); }

}
