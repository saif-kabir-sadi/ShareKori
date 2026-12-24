package com.sharekori.repository;

import com.sharekori.model.Resource;
import com.sharekori.model.ResourceStatus;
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
public interface ResourceRepository extends JpaRepository<Resource, Long> {

	@EntityGraph(attributePaths = "uploader")
	@Query("""
			SELECT r FROM Resource r
			WHERE r.status = :status
			  AND (:subject IS NULL OR LOWER(r.subject) = LOWER(:subject))
			  AND (:query IS NULL OR LOWER(r.title) LIKE LOWER(CONCAT('%', :query, '%'))
			       OR LOWER(COALESCE(r.description, '')) LIKE LOWER(CONCAT('%', :query, '%'))
			       OR LOWER(COALESCE(r.tags, '')) LIKE LOWER(CONCAT('%', :query, '%')))
			ORDER BY r.createdAt DESC
			""")
	Page<Resource> searchActiveResources(
			@Param("status") ResourceStatus status,
			@Param("subject") String subject,
			@Param("query") String query,
			Pageable pageable
	);

	@EntityGraph(attributePaths = "uploader")
	Optional<Resource> findWithUploaderById(Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM Resource r WHERE r.id = :id")
	Optional<Resource> findByIdForUpdate(@Param("id") Long id);

	@EntityGraph(attributePaths = "uploader")
	Page<Resource> findByUploaderIdAndStatusOrderByCreatedAtDesc(Long uploaderId, ResourceStatus status, Pageable pageable);

	@EntityGraph(attributePaths = "uploader")
	List<Resource> findByStatusOrderByCreatedAtDesc(ResourceStatus status, Pageable pageable);

	@EntityGraph(attributePaths = "uploader")
	List<Resource> findByStatusAndUploaderIdInOrderByCreatedAtDesc(
			ResourceStatus status,
			Collection<Long> uploaderIds,
			Pageable pageable
	);

	long countByStatus(ResourceStatus status);

	long countByStatusAndUploaderIdIn(ResourceStatus status, Collection<Long> uploaderIds);

	@EntityGraph(attributePaths = "uploader")
	@Query("""
			SELECT r FROM Resource r
			WHERE (:status IS NULL OR r.status = :status)
			  AND (:query IS NULL OR LOWER(r.title) LIKE LOWER(CONCAT('%', :query, '%'))
			       OR LOWER(r.subject) LIKE LOWER(CONCAT('%', :query, '%')))
			ORDER BY r.createdAt DESC, r.id DESC
			""")
	Page<Resource> findAdminResources(
			@Param("status") ResourceStatus status,
			@Param("query") String query,
			Pageable pageable
	);

	@Query("SELECT COALESCE(SUM(r.downloadCount), 0) FROM Resource r")
	long sumAllDownloads();
}
