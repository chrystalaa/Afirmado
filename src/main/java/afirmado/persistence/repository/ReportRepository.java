package afirmado.persistence.repository;

import afirmado.core.verification.VerificationReport;

import java.util.List;

/**
 * Defines storage and retrieval operations for verification reports.
 */
public interface ReportRepository {

    /**
     * Stores a generated verification report.
     *
     * @param report the verification report
     */
    void save(VerificationReport report);

    /**
     * Retrieves all verification reports, newest saved first.
     *
     * @return verification reports, newest saved first
     */
    List<VerificationReport> findAll();
}