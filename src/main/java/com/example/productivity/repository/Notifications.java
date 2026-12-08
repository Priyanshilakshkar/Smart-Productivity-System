package com.example.productivity.repository;

import com.example.productivity.Entities;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface Notifications extends JpaRepository<Entities.Notification, Long> {
    List<Entities.Notification> findByRecipientIdOrderByCreatedAtDesc(Long userId);
    Optional<Entities.Notification> findByIdAndRecipientId(Long id, Long userId);
    long countByRecipientIdAndIsReadFalse(Long userId);
}
