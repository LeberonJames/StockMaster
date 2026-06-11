package com.example.backend.repository;

import com.example.backend.entity.Strategy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StrategyRepository extends JpaRepository<Strategy, Integer> {

    List<Strategy> findByUserIdOrderByStrategyIdDesc(String userId);
}