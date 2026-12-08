package com.example.productivity.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.productivity.Entities.OrgUnit;
public interface OrgUnits extends JpaRepository<OrgUnit,Long>{
    boolean existsByParentId(Long parentId);
}
