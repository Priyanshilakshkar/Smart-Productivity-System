package com.example.productivity.repository;
import com.example.productivity.Domain;
import com.example.productivity.Entities;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.productivity.Entities.Goal;
import java.util.List;
import java.util.Optional;

public interface Goals extends JpaRepository<Goal,Long>{List<Goal> findByOwnerId(Long id); List<Goal> findByStatus(Domain.GoalStatus status);

}
