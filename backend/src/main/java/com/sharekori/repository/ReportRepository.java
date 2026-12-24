package com.sharekori.repository;

import com.sharekori.model.Report;
import com.sharekori.model.ReportStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {

	boolean existsByReporterIdAndResourceIdAndStatus(Long reporterId, Long resourceId, ReportStatus status);

	long countByStatus(ReportStatus status);

	@EntityGraph(attributePaths = {"reporter", "resource"})
	List<Report> findByOrderByCreatedAtDescIdDesc(Pageable pageable);

	@EntityGraph(attributePaths = {"reporter", "resource", "resource.uploader"})
	@Query("""
			SELECT r FROM Report r
			WHERE (:status IS NULL OR r.status = :status)
			ORDER BY r.createdAt DESC, r.id DESC
			""")
	Page<Report> findByOptionalStatus(@Param("status") ReportStatus status, Pageable pageable);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM Report r WHERE r.id = :id")
	Optional<Report> findByIdForUpdate(@Param("id") Long id);
}
