package com.example.productivity.repository;
import com.example.productivity.Domain;
import com.example.productivity.Entities;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.productivity.Entities.AppUser;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
public interface Users extends JpaRepository<AppUser,Long>{Optional<AppUser> findByEmail(String email);boolean existsByEmail(String email); long countByRole(Domain.Role role);boolean existsByOrgUnitId(Long orgUnitId);
    @EntityGraph(attributePaths = {"orgUnit"})
    List<AppUser> findAllByRole(Domain.Role role);
}
