package com.example.productivity.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.productivity.Entities.Kpi;
public interface Kpis extends JpaRepository<Kpi,Long>{}
