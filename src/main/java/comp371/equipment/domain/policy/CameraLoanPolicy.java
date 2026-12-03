package comp371.equipment.domain.policy;
public final class CameraLoanPolicy implements LoanPeriodPolicy {
    public int days() { return 3; }
}
