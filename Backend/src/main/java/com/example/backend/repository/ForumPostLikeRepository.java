package com.example.backend.repository;

import com.example.backend.entity.ForumPostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ForumPostLikeRepository extends JpaRepository<ForumPostLike, Integer> {

    boolean existsByPostIdAndUserId(Integer postId, String userId);

    long countByPostId(Integer postId);

    void deleteByPostIdAndUserId(Integer postId, String userId);

    List<ForumPostLike> findByUserIdOrderByCreatedTimeDesc(String userId);

    @Query("SELECT f.postId FROM ForumPostLike f WHERE f.userId = :userId ORDER BY f.createdTime DESC")
    List<Integer> findPostIdsByUserId(String userId);
}