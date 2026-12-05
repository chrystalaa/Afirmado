package afirmado.persistence.repository;

import afirmado.core.verification.VerificationReport;

import java.util.List;

/**
 * Defines the storage and retrieval operations
 * for verification reports.
 */
public interface ReportRepository {

    // stores a generated verification report
    void save(VerificationReport report);

    // retrieves all verification reports, newest saved first
    List<VerificationReport> findAll();
}