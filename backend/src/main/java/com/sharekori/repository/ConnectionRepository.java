package com.sharekori.repository;

import com.sharekori.model.Connection;
import com.sharekori.model.ConnectionStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConnectionRepository extends JpaRepository<Connection, Long> {

	@EntityGraph(attributePaths = {"requester", "addressee"})
	@Query("""
			SELECT c FROM Connection c
			WHERE (c.requester.id = :userA AND c.addressee.id = :userB)
			   OR (c.requester.id = :userB AND c.addressee.id = :userA)
			""")
	Optional<Connection> findBetweenUsers(@Param("userA") Long userA, @Param("userB") Long userB);

	@EntityGraph(attributePaths = {"requester", "addressee"})
	@Query("""
			SELECT c FROM Connection c
			WHERE c.status = :status
			  AND (c.requester.id = :userId OR c.addressee.id = :userId)
			ORDER BY c.createdAt DESC
			""")
	List<Connection> findAcceptedConnections(@Param("userId") Long userId, @Param("status") ConnectionStatus status);

	@EntityGraph(attributePaths = {"requester", "addressee"})
	@Query("""
			SELECT c FROM Connection c
			WHERE c.status = :status
			  AND c.addressee.id = :userId
			ORDER BY c.createdAt DESC
			""")
	List<Connection> findIncomingPending(@Param("userId") Long userId, @Param("status") ConnectionStatus status);

	@Query("""
			SELECT CASE
				WHEN c.requester.id = :userId THEN c.addressee.id
				ELSE c.requester.id
			END
			FROM Connection c
			WHERE c.status = :status
			  AND (c.requester.id = :userId OR c.addressee.id = :userId)
			""")
	List<Long> findConnectedUserIds(@Param("userId") Long userId, @Param("status") ConnectionStatus status);

	@EntityGraph(attributePaths = {"requester", "addressee"})
	Optional<Connection> findWithUsersById(Long id);
}
