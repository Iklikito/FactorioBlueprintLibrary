package com.beans.blueprints.repository;

import com.beans.blueprints.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    // Method-name query #4: "findBy" + the nested property post.id; Pageable adds LIMIT/OFFSET and ORDER BY.
    @EntityGraph(attributePaths = "author")
    Page<Review> findByPostId(Long postId, Pageable pageable);
}
