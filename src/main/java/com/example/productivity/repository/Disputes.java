package com.example.productivity.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.productivity.Entities.Dispute;

import java.util.List;

public interface Disputes extends JpaRepository<Dispute,Long>{
    List<Dispute> findAllByOrderByIdDesc();
}
