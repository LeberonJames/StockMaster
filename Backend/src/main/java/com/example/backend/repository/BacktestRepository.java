package com.example.backend.repository;

import com.example.backend.entity.Backtest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BacktestRepository extends JpaRepository<Backtest, Integer> {

    List<Backtest> findByStrategyIdOrderByBacktestIdDesc(Integer strategyId);

    Page<Backtest> findAllByOrderByBacktestIdDesc(Pageable pageable);

    long countByStrategyId(Integer strategyId);

    void deleteByStrategyId(Integer strategyId);
}
