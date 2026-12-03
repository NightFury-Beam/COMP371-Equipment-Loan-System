package comp371.equipment;
import comp371.equipment.application.*;
import comp371.equipment.persistence.memory.InMemoryStore;
import comp371.equipment.presentation.ConsoleApp;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import static org.junit.jupiter.api.Assertions.*;
class ConsoleAppTest {
    @Test void invalidMenuAndCategoryDoNotCrashConsole() {
        var store=new InMemoryStore();var bytes=new ByteArrayOutputStream();
        String input="bad\n9\nE1\nCamera\nINVALID\n0\n";
        new ConsoleApp(new LoanService(store,Clock.systemUTC()),new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),new PrintStream(bytes)).run();
        String output=bytes.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Choose a listed menu number"));assertTrue(output.contains("Invalid input"));
        assertTrue(output.contains("Goodbye"));assertTrue(store.equipment().findAll().isEmpty());
    }
    @Test void endOfInputDuringWorkflowExitsWithoutMutation() {
        var store=new InMemoryStore();SampleData.seed(store);var bytes=new ByteArrayOutputStream();
        new ConsoleApp(new LoanService(store,Clock.systemUTC()),new ByteArrayInputStream("2\nS101\n".getBytes(StandardCharsets.UTF_8)),new PrintStream(bytes)).run();
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains("Input ended"));assertTrue(store.loans().findAll().isEmpty());
    }
}
