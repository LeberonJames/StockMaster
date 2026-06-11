package com.example.backend.repository;

import com.example.backend.mongo.ForumPostCodeDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ForumPostCodeRepository extends MongoRepository<ForumPostCodeDocument, String> {

    Optional<ForumPostCodeDocument> findByPostId(Integer postId);

    void deleteByPostId(Integer postId);
}