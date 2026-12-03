package comp371.equipment.domain;
import java.time.LocalDate;
import java.util.Map;
public final class LoanStates {
    private LoanStates() {}
    private static final Map<LoanStatus, LoanState> STATES = Map.of(
        LoanStatus.REQUESTED, new RequestedState(), LoanStatus.APPROVED, new ApprovedState(),
        LoanStatus.REJECTED, new RejectedState(), LoanStatus.CHECKED_OUT, new CheckedOutState(),
        LoanStatus.OVERDUE, new OverdueState(), LoanStatus.RETURNED, new ReturnedState());
    public static LoanState forStatus(LoanStatus status) { return STATES.get(status); }

    static final class RequestedState implements LoanState {
        public Loan approve(Loan l) { return l.copy(LoanStatus.APPROVED, null, null, null, false, ""); }
        public Loan reject(Loan l, String reason) { return l.copy(LoanStatus.REJECTED, null, null, null, false, reason); }
    }
    static final class ApprovedState implements LoanState {
        public Loan checkOut(Loan l, LocalDate date, int days) {
            if (date.isBefore(l.requestedOn())) throw new RuleViolation("Check-out cannot precede the request.");
            if (days < 1) throw new RuleViolation("Loan period must be positive.");
            return l.copy(LoanStatus.CHECKED_OUT, date, date.plusDays(days), null, false, l.decisionNote());
        }
    }
    static final class CheckedOutState implements LoanState {
        public Loan returnOn(Loan l, LocalDate date) { return returned(l, date); }
        public Loan flagOverdue(Loan l, LocalDate date) {
            return date.isAfter(l.dueOn()) ? l.copy(LoanStatus.OVERDUE, l.checkedOutOn(), l.dueOn(), null, false, l.decisionNote()) : l;
        }
    }
    static final class OverdueState implements LoanState {
        public Loan returnOn(Loan l, LocalDate date) { return returned(l, date); }
    }
    static final class ReturnedState implements LoanState {}
    static final class RejectedState implements LoanState {}
    private static Loan returned(Loan l, LocalDate date) {
        if (date.isBefore(l.checkedOutOn())) throw new RuleViolation("Return cannot precede check-out.");
        return l.copy(LoanStatus.RETURNED, l.checkedOutOn(), l.dueOn(), date, date.isAfter(l.dueOn()), l.decisionNote());
    }
}
