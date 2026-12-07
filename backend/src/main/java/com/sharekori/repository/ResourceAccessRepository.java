package com.sharekori.repository;

import com.sharekori.model.ResourceAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Set;

@Repository
public interface ResourceAccessRepository extends JpaRepository<ResourceAccess, Long> {

	boolean existsByUserIdAndResourceId(Long userId, Long resourceId);

	@Query("SELECT ra.resource.id FROM ResourceAccess ra WHERE ra.user.id = :userId AND ra.resource.id IN :resourceIds")
	Set<Long> findUnlockedResourceIds(@Param("userId") Long userId, @Param("resourceIds") Collection<Long> resourceIds);
}
