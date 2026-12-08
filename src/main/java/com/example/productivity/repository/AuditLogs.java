package com.example.productivity.repository;

import com.example.productivity.Entities;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogs extends JpaRepository<Entities.AuditLog, Long> {
    List<Entities.AuditLog> findAllByOrderByCreatedAtDesc();
}
