package com.example.depwatch.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DependencyRepository extends JpaRepository<DependencyRecord, Long> {

    List<DependencyRecord> findByProjectId(Long projectId);

    @Query("SELECT d FROM DependencyRecord d WHERE d.project.id = :projectId " +
           "AND (:status IS NULL OR d.status = :status) " +
           "AND (:vulnerable IS NULL OR d.vulnerable = :vulnerable) " +
           "ORDER BY d.vulnerable DESC, d.name ASC")
    List<DependencyRecord> findFiltered(Long projectId, String status, Boolean vulnerable);

    @Modifying
    @Query("DELETE FROM DependencyRecord d WHERE d.project.id = :projectId")
    void deleteByProjectId(Long projectId);
}
