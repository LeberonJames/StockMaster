package com.example.backend.repository;

import com.example.backend.entity.ForumComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ForumCommentRepository extends JpaRepository<ForumComment, Integer> {

    List<ForumComment> findByPostIdAndStatusOrderByCreatedTimeAsc(Integer postId, Integer status);

    Page<ForumComment> findByPostId(Integer postId, Pageable pageable);

    long countByPostIdAndStatus(Integer postId, Integer status);
}
