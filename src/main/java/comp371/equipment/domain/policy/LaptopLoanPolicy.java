package comp371.equipment.domain.policy;
public final class LaptopLoanPolicy implements LoanPeriodPolicy {
    public int days() { return 7; }
}
