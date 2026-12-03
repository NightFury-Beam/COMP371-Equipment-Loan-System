package comp371.equipment.persistence.mongo;
import comp371.equipment.repository.*;
import com.mongodb.*;
import com.mongodb.client.*;
import org.bson.Document;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
public final class MongoStore implements RepositoryStore {
    private final MongoClient client;
    private final ClientSession session;
    private final StudentRepository students;
    private final EquipmentRepository equipment;
    private final LoanRepository loans;
    private static final TransactionOptions OPTIONS = TransactionOptions.builder()
        .readConcern(ReadConcern.SNAPSHOT).writeConcern(WriteConcern.MAJORITY)
        .readPreference(ReadPreference.primary()).build();
    public MongoStore(String uri, String databaseName) {
        if (uri == null || uri.isBlank()) throw new IllegalArgumentException("MONGODB_URI is not configured.");
        if (!databaseName.matches("[A-Za-z0-9_]{1,60}")) throw new IllegalArgumentException("Database name must use letters, digits or underscores.");
        var settings = MongoClientSettings.builder().applyConnectionString(new ConnectionString(uri))
            .applyToClusterSettings(b -> b.serverSelectionTimeout(15, TimeUnit.SECONDS))
            .applyToSocketSettings(b -> b.connectTimeout(10, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)).build();
        client = MongoClients.create(settings);
        try {
            var db = client.getDatabase(databaseName);
            db.runCommand(new Document("ping", 1));
            List<String> names = db.listCollectionNames().into(new ArrayList<>());
            for (String name : List.of("students", "equipment", "loans")) {
                if (!names.contains(name)) db.createCollection(name);
            }
            session = client.startSession();
            students = new MongoStudentRepository(db.getCollection("students"), session);
            equipment = new MongoEquipmentRepository(db.getCollection("equipment"), session);
            loans = new MongoLoanRepository(db.getCollection("loans"), session);
        } catch (RuntimeException e) { client.close(); throw e; }
    }
    public StudentRepository students() { return students; }
    public EquipmentRepository equipment() { return equipment; }
    public LoanRepository loans() { return loans; }
    public <T> T transaction(Supplier<T> work) { return session.withTransaction(work::get, OPTIONS); }
    public void close() { session.close(); client.close(); }
}
