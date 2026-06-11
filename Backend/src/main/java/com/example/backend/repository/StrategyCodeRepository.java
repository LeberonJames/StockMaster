package com.example.backend.repository;

import com.example.backend.mongo.StrategyCodeDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface StrategyCodeRepository extends MongoRepository<StrategyCodeDocument, String> {

    Optional<StrategyCodeDocument> findByStrategyId(Integer strategyId);

    void deleteByStrategyId(Integer strategyId);
}