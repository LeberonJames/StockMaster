package com.example.backend.repository;

import com.example.backend.entity.ForumPostFavorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ForumPostFavoriteRepository extends JpaRepository<ForumPostFavorite, Integer> {

    boolean existsByPostIdAndUserId(Integer postId, String userId);

    long countByPostId(Integer postId);

    void deleteByPostIdAndUserId(Integer postId, String userId);

    List<ForumPostFavorite> findByUserIdOrderByCreatedTimeDesc(String userId);

    @Query("SELECT f.postId FROM ForumPostFavorite f WHERE f.userId = :userId ORDER BY f.createdTime DESC")
    List<Integer> findPostIdsByUserId(String userId);
}