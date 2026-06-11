package com.example.backend.repository;

import com.example.backend.entity.ForumPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;

public interface ForumPostRepository extends JpaRepository<ForumPost, Integer> {

    Page<ForumPost> findByStatus(Integer status, Pageable pageable);

    Page<ForumPost> findByPostIdInAndStatus(Collection<Integer> postIds, Integer status, Pageable pageable);

    @Query("""
            SELECT p
            FROM ForumPost p
            WHERE p.status = :status
              AND (
                    p.title LIKE %:keyword%
                    OR p.content LIKE %:keyword%
                  )
            """)
    Page<ForumPost> searchByKeyword(Integer status, String keyword, Pageable pageable);
}