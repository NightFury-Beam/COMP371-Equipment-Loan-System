package comp371.equipment.demo;
import comp371.equipment.Main;
import comp371.equipment.application.*;
import comp371.equipment.domain.*;
import comp371.equipment.domain.policy.*;
import comp371.equipment.persistence.memory.InMemoryStore;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
public final class Demo {
    private Demo() {}
    public static void memory() {
        var store=new InMemoryStore(); SampleData.seed(store);
        Clock day1=Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"),ZoneOffset.UTC);
        var ids=new AtomicInteger();
        var s=new LoanService(store,day1,()->"DEMO-L"+ids.incrementAndGet(), Map.of(
            EquipmentCategory.CAMERA,new CameraLoanPolicy(),EquipmentCategory.LAPTOP,new LaptopLoanPolicy()));
        System.out.println("Campus Equipment Desk - reproducible scenario (in-memory, dates controlled)");
        System.out.println("F1 REQUEST: " + s.request("S101","CAM01").status());
        System.out.println("F2 APPROVE: " + s.approve("DEMO-L1").status());
        Loan checked=s.checkOut("DEMO-L1");
        System.out.println("F3 CHECK OUT: " + checked.status()+"; due="+checked.dueOn());
        reject("Unavailable item",()->s.request("S102","CAM01"));
        reject("Inactive student",()->s.request("S103","LAP01"));
        Loan denied=s.request("S102","LAP01");
        System.out.println("F2 REJECT: " + s.reject(denied.id(),"Required course approval not provided").status());
        var later=new LoanService(store,Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"),ZoneOffset.UTC));
        System.out.println("F5 FLAG OVERDUE: " + later.flagOverdue()+" loan; status="+later.loan("DEMO-L1").status());
        reject("Overdue borrower",()->later.request("S101","LAP02"));
        Loan returned=later.returnLoan("DEMO-L1");
        System.out.println("F4 RETURN: " + returned.status()+"; late="+returned.lateReturn());
        System.out.println("CAM01 available again: " + store.equipment().findById("CAM01").orElseThrow().available());
        System.out.println("New request after return: " + later.request("S101","LAP02").status());
        reject("Return before check-out",()->later.returnLoan(later.history("S101").stream().filter(l->l.status()==LoanStatus.REQUESTED).findFirst().orElseThrow().id()));
        System.out.println("SCENARIO COMPLETE");
    }
    private static void reject(String label,Runnable action) {
        try { action.run(); throw new IllegalStateException("Expected rejection: "+label); }
        catch(RuleViolation e) { System.out.println("REJECTED ["+label+"]: "+e.getMessage()); }
    }
    public static void mongo(String mode,String run) {
        if(!run.matches("[A-Za-z0-9_-]{1,40}"))throw new IllegalArgumentException("Use a short alphanumeric run label.");
        String student="DEMO-S-"+run,equipment="DEMO-E-"+run,loan="DEMO-L-"+run;
        try(var store=Main.openMongo()) {
            var service=new LoanService(store,Clock.systemDefaultZone(),()->loan,Map.of(
                EquipmentCategory.CAMERA,new CameraLoanPolicy(),EquipmentCategory.LAPTOP,new LaptopLoanPolicy()));
            switch(mode) {
                case "--mongo-demo-write" -> {
                    service.registerStudent(student,"Persistence demonstration",true);
                    service.registerEquipment(equipment,"Persistence camera",EquipmentCategory.CAMERA);
                    service.request(student,equipment);service.approve(loan);Loan result=service.checkOut(loan);
                    System.out.println("PROCESS 1: student, equipment and loan saved to MongoDB.");
                    System.out.println("Loan "+result.id()+" status="+result.status()+" due="+result.dueOn());
                    System.out.println("Equipment available="+store.equipment().findById(equipment).orElseThrow().available());
                }
                case "--mongo-demo-read" -> {
                    Loan found=service.loan(loan);
                    require(found.status()==LoanStatus.CHECKED_OUT,"Expected persisted CHECKED_OUT loan");
                    require(!store.equipment().findById(equipment).orElseThrow().available(),"Expected held equipment");
                    require(store.students().findById(student).orElseThrow().active(),"Expected saved student");
                    System.out.println("PROCESS 2: retrieved student, unavailable equipment and CHECKED_OUT loan after restart.");
                    System.out.println("RETURN: "+service.returnLoan(loan).status());
                }
                case "--mongo-demo-verify" -> {
                    require(service.loan(loan).status()==LoanStatus.RETURNED,"Expected persisted RETURNED loan");
                    require(store.equipment().findById(equipment).orElseThrow().available(),"Expected available equipment");
                    System.out.println("PROCESS 3: RETURNED status and restored equipment availability survived another restart.");
                    System.out.println("MONGODB PERSISTENCE VERIFIED");
                }
                default -> throw new IllegalArgumentException("Unknown MongoDB demo option.");
            }
        }
    }
    private static void require(boolean value,String message) { if(!value)throw new IllegalStateException(message); }
}
