package comp371.equipment;
import comp371.equipment.domain.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
class LoanStateTest {
    private final LocalDate date=LocalDate.of(2026,12,1);
    private Loan request(){return Loan.request("L1","S1","E1",date);}
    @Test void terminalStatesRejectFurtherTransitions() {
        Loan rejected=request().reject("Declined"),returned=request().approve().checkOut(date,3).returnOn(date);
        for(Loan loan:new Loan[]{rejected,returned}) {
            assertThrows(RuleViolation.class,loan::approve);
            assertThrows(RuleViolation.class,()->loan.checkOut(date,3));
            assertThrows(RuleViolation.class,()->loan.returnOn(date));
            assertEquals(loan,loan.flagOverdue(date.plusDays(20)));
        }
    }
    @Test void invalidChronologyAndLoanPeriodAreRejected() {
        Loan approved=request().approve();
        assertThrows(RuleViolation.class,()->approved.checkOut(date.minusDays(1),3));
        assertThrows(RuleViolation.class,()->approved.checkOut(date,0));
        Loan checked=approved.checkOut(date,3);
        assertThrows(RuleViolation.class,()->checked.returnOn(date.minusDays(1)));
    }
    @Test void stateActionsDoNotMutateEarlierLoanSnapshot() {
        Loan original=request();Loan approved=original.approve();
        assertEquals(LoanStatus.REQUESTED,original.status());assertEquals(LoanStatus.APPROVED,approved.status());
        assertThrows(RuleViolation.class,approved::approve);
    }
}
