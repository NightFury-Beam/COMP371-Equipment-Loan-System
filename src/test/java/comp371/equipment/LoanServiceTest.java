package comp371.equipment;
import comp371.equipment.application.*;
import comp371.equipment.domain.*;
import comp371.equipment.domain.policy.*;
import comp371.equipment.persistence.memory.InMemoryStore;
import comp371.equipment.repository.*;
import org.junit.jupiter.api.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;
class LoanServiceTest {
    private InMemoryStore store;
    private LoanService service;
    private AtomicInteger ids;
    @BeforeEach void setup() {
        store=new InMemoryStore(); SampleData.seed(store); ids=new AtomicInteger(); service=on("2026-12-01");
    }
    private LoanService on(String date) {
        return new LoanService(store,Clock.fixed(LocalDate.parse(date).atStartOfDay().toInstant(ZoneOffset.UTC),ZoneOffset.UTC),
            ()->"T"+ids.incrementAndGet(),Map.of(EquipmentCategory.CAMERA,new CameraLoanPolicy(),EquipmentCategory.LAPTOP,new LaptopLoanPolicy()));
    }
    private Loan checkedOut(String student,String item) {
        Loan loan=service.request(student,item);service.approve(loan.id());return service.checkOut(loan.id());
    }
    @Test void requestCreatesPendingLoanWithoutReservingItem() {
        Loan l=service.request("S101","CAM01");
        assertEquals(LoanStatus.REQUESTED,store.loans().findById(l.id()).orElseThrow().status());
        assertTrue(store.equipment().findById("CAM01").orElseThrow().available());
    }
    @Test void inactiveStudentRejectedWithoutChanges() {
        assertThrows(RuleViolation.class,()->service.request("S103","CAM01"));
        assertTrue(service.allLoans().isEmpty()); assertEquals(4,service.availableEquipment("").size());
    }
    @Test void unavailableItemRejectedWithoutNewLoan() {
        checkedOut("S101","CAM01");
        assertThrows(RuleViolation.class,()->service.request("S102","CAM01"));assertEquals(1,service.allLoans().size());
    }
    @Test void threeOpenLoansBlockFourthRequest() {
        service.request("S101","CAM01");service.request("S101","CAM02");service.request("S101","LAP01");
        assertThrows(RuleViolation.class,()->service.request("S101","LAP02"));assertEquals(3,service.history("S101").size());
    }
    @Test void duplicateOpenRequestRejected() {
        service.request("S101","CAM01");assertThrows(RuleViolation.class,()->service.request("S101","CAM01"));
        assertEquals(1,service.allLoans().size());
    }
    @Test void rejectionRecordsReasonAndReleasesLoanAllowance() {
        Loan l=service.request("S101","CAM01");Loan rejected=service.reject(l.id(),"Not needed for course");
        assertEquals(LoanStatus.REJECTED,rejected.status());assertEquals("Not needed for course",rejected.decisionNote());
        assertEquals(LoanStatus.REQUESTED,service.request("S101","CAM01").status());
    }
    @Test void emptyRejectionReasonLeavesRequestUnchanged() {
        Loan l=service.request("S101","CAM01");assertThrows(RuleViolation.class,()->service.reject(l.id(),"  "));
        assertEquals(l,service.loan(l.id()));
    }
    @Test void cameraAndLaptopUseDifferentLoanStrategies() {
        assertEquals(LocalDate.of(2026,12,4),checkedOut("S101","CAM01").dueOn());
        assertEquals(LocalDate.of(2026,12,8),checkedOut("S101","LAP01").dueOn());
    }
    @Test void approvedRequestCanBeCheckedOutAtThreeOpenLoans() {
        Loan l=service.request("S101","CAM01");service.request("S101","CAM02");service.request("S101","LAP01");
        service.approve(l.id());assertEquals(LoanStatus.CHECKED_OUT,service.checkOut(l.id()).status());
    }
    @Test void competingApprovalsCannotCheckOutSameItem() {
        Loan a=service.request("S101","CAM01"),b=service.request("S102","CAM01");
        service.approve(a.id());service.approve(b.id());service.checkOut(a.id());
        assertThrows(RuleViolation.class,()->service.checkOut(b.id()));assertEquals(LoanStatus.APPROVED,service.loan(b.id()).status());
        assertFalse(store.equipment().findById("CAM01").orElseThrow().available());
    }
    @Test void dueDateItselfIsNotOverdue() {
        Loan l=checkedOut("S101","CAM01");LoanService due=on("2026-12-04");
        assertEquals(0,due.flagOverdue());assertEquals(LoanStatus.CHECKED_OUT,due.loan(l.id()).status());
        assertFalse(due.returnLoan(l.id()).lateReturn());
    }
    @Test void pastDueBlocksRequestEvenBeforeFlagging() {
        checkedOut("S101","CAM01");LoanService later=on("2026-12-05");
        assertThrows(RuleViolation.class,()->later.request("S101","LAP01"));assertEquals(1,later.allLoans().size());
    }
    @Test void flagOverdueIsIdempotentAndLateReturnRestoresEligibility() {
        Loan l=checkedOut("S101","CAM01");LoanService later=on("2026-12-05");
        assertEquals(1,later.flagOverdue());assertEquals(0,later.flagOverdue());
        assertEquals(LoanStatus.OVERDUE,later.loan(l.id()).status());
        assertThrows(RuleViolation.class,()->later.request("S101","LAP01"));
        Loan returned=later.returnLoan(l.id());assertTrue(returned.lateReturn());assertEquals(LocalDate.of(2026,12,5),returned.returnedOn());
        assertTrue(store.equipment().findById("CAM01").orElseThrow().available());
        assertEquals(LoanStatus.REQUESTED,later.request("S101","LAP01").status());
    }
    @Test void returningBeforeCheckoutOrTwiceIsRejected() {
        Loan l=service.request("S101","CAM01");assertThrows(RuleViolation.class,()->service.returnLoan(l.id()));
        service.approve(l.id());service.checkOut(l.id());service.returnLoan(l.id());
        assertThrows(RuleViolation.class,()->service.returnLoan(l.id()));
    }
    @Test void checkoutRequiresApprovalAndRechecksEligibility() {
        Loan camera=service.request("S101","CAM01"),laptop=service.request("S101","LAP01");
        assertThrows(RuleViolation.class,()->service.checkOut(camera.id()));
        service.approve(camera.id());service.checkOut(camera.id());service.approve(laptop.id());
        assertThrows(RuleViolation.class,()->on("2026-12-05").checkOut(laptop.id()));
        assertTrue(store.equipment().findById("LAP01").orElseThrow().available());
    }
    @Test void searchAndHistoryRespectAvailabilityAndStudent() {
        Loan l=checkedOut("S101","CAM01");service.request("S102","LAP01");
        assertEquals(List.of("CAM02"),service.availableEquipment("CAMERA").stream().map(EquipmentItem::id).toList());
        assertEquals(List.of(l),service.history("S101"));
    }
    @Test void registrationRejectsDuplicateAndBlankFields() {
        assertThrows(RuleViolation.class,()->service.registerEquipment("CAM01","Changed",EquipmentCategory.LAPTOP));
        assertEquals("Canon campus camera kit",store.equipment().findById("CAM01").orElseThrow().name());
        assertThrows(RuleViolation.class,()->service.registerEquipment(" ","New camera",EquipmentCategory.CAMERA));
        assertThrows(RuleViolation.class,()->service.request("UNKNOWN","CAM01"));
        assertThrows(RuleViolation.class,()->service.request("S101","UNKNOWN"));
    }
    @Test void seedDoesNotResetBorrowedEquipment() {
        checkedOut("S101","CAM01");SampleData.seed(store);
        assertFalse(store.equipment().findById("CAM01").orElseThrow().available());assertEquals(1,service.allLoans().size());
    }
    @Test void failedLoanWriteRollsBackEquipmentChange() {
        Loan loan=service.request("S101","CAM01");service.approve(loan.id());
        RepositoryStore failing=new RepositoryStore() {
            public StudentRepository students(){return store.students();}
            public EquipmentRepository equipment(){return store.equipment();}
            public LoanRepository loans(){return new LoanRepository(){
                public Optional<Loan> findById(String id){return store.loans().findById(id);}
                public List<Loan> findAll(){return store.loans().findAll();}
                public void save(Loan l){throw new IllegalStateException("Simulated write failure");}
            };}
            public <T>T transaction(Supplier<T> action){return store.transaction(action);}
        };
        var failureService=new LoanService(failing,Clock.systemUTC());
        assertThrows(IllegalStateException.class,()->failureService.checkOut(loan.id()));
        assertTrue(store.equipment().findById("CAM01").orElseThrow().available());
        assertEquals(LoanStatus.APPROVED,service.loan(loan.id()).status());
    }
}
