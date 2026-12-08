package com.example.productivity.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.productivity.Entities.Progress;
import com.example.productivity.Domain.Approval;
import java.util.List;
import java.util.Optional;

public interface Progresses extends JpaRepository<Progress,Long>{List<Progress> findByEmployeeIdAndPeriodAndApproval(Long id,String period,Approval approval); long countByApproval(Approval approval);List<Progress> findByEmployeeIdOrderByIdDesc(Long employeeId);
    Optional<Progress> findTopByGoal_IdAndApprovalOrderBySubmittedAtDesc(
            Long goalId,
            Approval approval
    );
}
