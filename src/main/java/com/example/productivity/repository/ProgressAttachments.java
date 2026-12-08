package com.example.productivity.repository;

import com.example.productivity.ProgressAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProgressAttachments extends JpaRepository<ProgressAttachment, Long> {
    List<ProgressAttachment> findByProgress_Id(Long progressId);
}
