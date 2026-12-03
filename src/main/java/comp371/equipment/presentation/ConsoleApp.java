package comp371.equipment.presentation;
import comp371.equipment.application.LoanService;
import comp371.equipment.domain.*;
import java.io.*;
import java.util.*;
public final class ConsoleApp {
    private final LoanService service;
    private final Scanner input;
    private final PrintStream out;
    public ConsoleApp(LoanService service, InputStream input, PrintStream out) {
        this.service = service; this.input = new Scanner(input); this.out = out;
    }
    public void run() {
        out.println("\nCAMPUS EQUIPMENT DESK");
        out.println("Student requests and staff lending | Today: " + service.today());
        out.println("Role labels organize tasks; this coursework app has no authentication.");
        while (true) {
            out.println("\nSTUDENT: 1 Search available equipment  2 Request loan  3 Loan history");
            out.println("STAFF:   4 Review requests  5 Approve/reject  6 Check out  7 Return");
            out.println("         8 Flag overdue  9 Register equipment  10 List students  11 All loans");
            out.println("         12 Register student  0 Exit");
            String choice = ask("Choose");
            if (choice == null || choice.equals("0")) { out.println("Goodbye."); return; }
            try {
                switch (choice) {
                    case "1" -> showEquipment(service.availableEquipment(required("Search (enter * for all)").replace("*", "")));
                    case "2" -> showLoan(service.request(required("Student ID"), required("Equipment ID")));
                    case "3" -> showLoans(service.history(required("Student ID")));
                    case "4" -> showLoans(service.allLoans().stream().filter(l -> l.status() == LoanStatus.REQUESTED).toList());
                    case "5" -> {
                        String id = required("Loan ID"); String action = required("Approve (a) or reject (r)");
                        if (action.equalsIgnoreCase("a")) showLoan(service.approve(id));
                        else if (action.equalsIgnoreCase("r")) showLoan(service.reject(id, required("Rejection reason")));
                        else out.println("Enter a or r. No changes saved.");
                    }
                    case "6" -> showLoan(service.checkOut(required("Loan ID")));
                    case "7" -> showLoan(service.returnLoan(required("Loan ID")));
                    case "8" -> out.println("Newly flagged overdue loans: " + service.flagOverdue());
                    case "9" -> {
                        String id=required("Equipment ID"), name=required("Equipment name");
                        EquipmentCategory category=EquipmentCategory.valueOf(required("Category (CAMERA/LAPTOP)").toUpperCase(Locale.ROOT));
                        showEquipment(List.of(service.registerEquipment(id, name, category)));
                    }
                    case "10" -> service.students().forEach(s -> out.printf("%s  %s  %s%n", s.id(), s.name(), s.active() ? "ACTIVE" : "INACTIVE"));
                    case "11" -> showLoans(service.allLoans());
                    case "12" -> {
                        String id=required("Student ID"), name=required("Student name"), active=required("Active student? (y/n)");
                        if (!active.equalsIgnoreCase("y") && !active.equalsIgnoreCase("n")) throw new RuleViolation("Enter y or n.");
                        service.registerStudent(id, name, active.equalsIgnoreCase("y"));out.println("Student registered.");
                    }
                    default -> out.println("Choose a listed menu number.");
                }
            } catch (RuleViolation e) { out.println("Not saved: " + e.getMessage()); }
              catch (IllegalArgumentException e) { out.println("Invalid input. Use CAMERA or LAPTOP for category."); }
              catch (NoSuchElementException e) { out.println("Input ended. Goodbye."); return; }
        }
    }
    private String ask(String label) { out.print(label + ": "); return input.hasNextLine() ? input.nextLine().trim() : null; }
    private String required(String label) { String value=ask(label); if(value==null)throw new NoSuchElementException(); return value; }
    private void showEquipment(List<EquipmentItem> items) {
        if(items.isEmpty())out.println("No matching available equipment.");
        for(var e:items)out.printf("%s  %-30s  %s%n",e.id(),e.name(),e.category());
    }
    private void showLoans(List<Loan> loans) { if(loans.isEmpty())out.println("No loans found.");else loans.forEach(this::showLoan); }
    private void showLoan(Loan l) {
        out.printf("%n%s | %s | Student %s | Item %s%n", l.id(),l.status(),l.studentId(),l.equipmentId());
        if(l.dueOn()!=null)out.println("Due: " + l.dueOn());
        if(l.returnedOn()!=null)out.println("Returned: " + l.returnedOn() + (l.lateReturn() ? " (LATE)" : " (on time)"));
        if(!l.decisionNote().isBlank())out.println("Reason: " + l.decisionNote());
    }
}
