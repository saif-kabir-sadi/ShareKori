package com.sharekori.repository;

import com.sharekori.model.AccountStatus;
import com.sharekori.model.Role;
import com.sharekori.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByUsernameIgnoreCase(String username);

	Optional<User> findByEmailIgnoreCase(String email);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT u FROM User u WHERE u.id = :id")
	Optional<User> findByIdForUpdate(@Param("id") Long id);

	@Modifying(flushAutomatically = true)
	@Query("""
			UPDATE User u SET u.points = u.points + :amount
			WHERE u.id = :id AND u.points BETWEEN :minimum AND :maximum
			""")
	int adjustPoints(@Param("id") Long id, @Param("amount") int amount,
			@Param("minimum") int minimum, @Param("maximum") int maximum);

	@Query("""
			SELECT u FROM User u
			WHERE u.id <> :currentUserId
			  AND u.status <> :excludedStatus
			  AND (:query IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%'))
			       OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :query, '%')))
			ORDER BY u.createdAt DESC, u.id DESC
			""")
	Page<User> discoverUsers(
			@Param("currentUserId") Long currentUserId,
			@Param("excludedStatus") AccountStatus excludedStatus,
			@Param("query") String query,
			Pageable pageable
	);

	@Query("""
			SELECT u FROM User u
			WHERE (:query IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%'))
			   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%'))
			   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :query, '%')))
			ORDER BY u.createdAt DESC, u.id DESC
			""")
	Page<User> searchAllUsers(@Param("query") String query, Pageable pageable);

	boolean existsByUsernameIgnoreCase(String username);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByRole(Role role);
}
