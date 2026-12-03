package comp371.equipment;
import comp371.equipment.application.*;
import comp371.equipment.persistence.memory.InMemoryStore;
import comp371.equipment.persistence.mongo.MongoStore;
import comp371.equipment.presentation.ConsoleApp;
import comp371.equipment.repository.RepositoryStore;
import comp371.equipment.demo.Demo;
import java.time.Clock;
import java.util.*;
import java.util.logging.*;
public final class Main {
    private Main() {}
    public static void main(String[] args) {
        Logger.getLogger("org.mongodb.driver").setLevel(Level.SEVERE);
        Set<String> flags = new HashSet<>(Arrays.asList(args));
        if (flags.contains("--help")) {
            System.out.println("Campus Equipment Desk: [--memory] [--seed] | --demo | --mongo-demo-write RUN | --mongo-demo-read RUN | --mongo-demo-verify RUN");
            return;
        }
        try {
            if (flags.contains("--demo")) { Demo.memory(); return; }
            if (args.length == 2 && args[0].startsWith("--mongo-demo-")) { Demo.mongo(args[0], args[1]); return; }
            if (flags.stream().anyMatch(f -> !Set.of("--memory", "--seed").contains(f)))
                throw new IllegalArgumentException("Unknown option. Run with --help.");
            try (RepositoryStore store = flags.contains("--memory") ? new InMemoryStore() : openMongo()) {
                if (flags.contains("--seed")) SampleData.seed(store);
                System.out.println(flags.contains("--memory") ? "IN-MEMORY MODE: data is lost on exit." : "MONGODB MODE: changes persist across runs.");
                new ConsoleApp(new LoanService(store, Clock.systemDefaultZone()), System.in, System.out).run();
            }
        } catch (com.mongodb.MongoException e) {
            System.err.println("Database operation failed. Check Atlas network access, database-user permissions and MONGODB_URI. No credentials are printed.");
            System.exit(1);
        } catch (IllegalArgumentException | comp371.equipment.domain.RuleViolation e) {
            System.err.println(e.getMessage()); System.exit(1);
        }
    }
    public static MongoStore openMongo() {
        String database = System.getenv().getOrDefault("MONGODB_DATABASE", "comp371_equipment_project");
        return new MongoStore(System.getenv("MONGODB_URI"), database);
    }
}
