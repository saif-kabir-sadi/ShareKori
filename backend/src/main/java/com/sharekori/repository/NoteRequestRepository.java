package com.sharekori.repository;

import com.sharekori.model.NoteRequest;
import com.sharekori.model.NoteRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface NoteRequestRepository extends JpaRepository<NoteRequest, Long> {

	@EntityGraph(attributePaths = {"requester", "fulfilledBy", "fulfilledResource"})
	@Query("""
			SELECT nr FROM NoteRequest nr
			WHERE (:status IS NULL OR nr.status = :status)
			  AND (:subject IS NULL OR LOWER(nr.subject) = LOWER(:subject))
			ORDER BY nr.createdAt DESC
			""")
	Page<NoteRequest> findRequests(
			@Param("status") NoteRequestStatus status,
			@Param("subject") String subject,
			Pageable pageable
	);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT nr FROM NoteRequest nr WHERE nr.id = :id")
	Optional<NoteRequest> findByIdForUpdate(@Param("id") Long id);

	@EntityGraph(attributePaths = {"requester", "fulfilledBy", "fulfilledResource"})
	List<NoteRequest> findByStatusOrderByCreatedAtDesc(NoteRequestStatus status, Pageable pageable);

	@EntityGraph(attributePaths = {"requester", "fulfilledBy", "fulfilledResource"})
	List<NoteRequest> findByStatusAndRequesterIdInOrderByCreatedAtDesc(
			NoteRequestStatus status,
			Collection<Long> requesterIds,
			Pageable pageable
	);

	long countByStatus(NoteRequestStatus status);

	long countByStatusAndRequesterIdIn(NoteRequestStatus status, Collection<Long> requesterIds);
}
