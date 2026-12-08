package com.example.productivity.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.productivity.Entities.Score;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
public interface Scores extends JpaRepository<Score,Long>{Optional<Score> findTopByEmployeeIdAndPeriodOrderByCalculatedAtDesc(Long id,String period);
    @Query(value = "SELECT AVG(score) FROM productivity_scores", nativeQuery = true)
    Double findAverageScore();
    List<Score> findAllByOrderByCalculatedAtDesc();
    List<Score> findByEmployeeIdOrderByCalculatedAtAsc(Long employeeId);
    @Query(value = """
    SELECT
        ou.id AS department_id,
        ou.name AS department_name,
        AVG(ps.score) AS average_score,
        COUNT(ps.id) AS total_records
    FROM productivity_scores ps
    JOIN app_users au ON au.id = ps.employee_id
    JOIN org_units ou ON ou.id = au.org_unit_id
    GROUP BY ou.id, ou.name
    ORDER BY AVG(ps.score) DESC
    """, nativeQuery = true)
    List<Object[]> findDepartmentProductivity();
}
