package com.sharekori.repository;

import com.sharekori.model.Warning;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WarningRepository extends JpaRepository<Warning, Long> {

	@EntityGraph(attributePaths = {"admin", "user"})
	List<Warning> findByOrderByCreatedAtDescIdDesc(Pageable pageable);

	@EntityGraph(attributePaths = {"user", "admin", "resource"})
	List<Warning> findByUserIdOrderByCreatedAtDesc(Long userId);

	@EntityGraph(attributePaths = {"user", "admin", "resource"})
	Optional<Warning> findWithDetailsById(Long id);
}
