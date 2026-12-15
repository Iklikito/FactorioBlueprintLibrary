package com.beans.blueprints.repository;

import com.beans.blueprints.entity.Category;
import com.beans.blueprints.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    // Method-name query #3: a demo of the derived-query requirement; the real search is the @Query below.
    List<Post> findByCategoryAndAuthorUsername(Category category, String username);

    List<Post> findByAuthorId(Long authorId);

    List<Post> findByLikedById(Long userId);

    /**
     * Custom @Query #1: the main search. Every filter is optional: a null parameter switches
     * its condition off, so any combination (or none) works with ONE query.
     *
     * Note the order "column = :param OR :param IS NULL": the typed comparison comes first so
     * Hibernate infers the parameter type from the column. With ":param IS NULL" first, a null
     * parameter has no type to bind and some databases (H2, PostgreSQL) complain.
     *
     * @EntityGraph fetches the author together with the page (no N+1 when mapping to DTOs).
     * Sorting comes from the Pageable and is appended as ORDER BY on alias "p".
     */
    @EntityGraph(attributePaths = "author")
    @Query("""
            SELECT p FROM Post p
            WHERE (p.category = :category OR :category IS NULL)
              AND (p.author.username = :author OR :author IS NULL)
              AND (LOWER(p.title) LIKE LOWER(CONCAT('%', :title, '%')) OR :title IS NULL)
              AND (p.likeCount >= :minLikes OR :minLikes IS NULL)
            """)
    Page<Post> search(@Param("category") Category category,
                      @Param("author") String author,
                      @Param("title") String title,
                      @Param("minLikes") Integer minLikes,
                      Pageable pageable);

    /**
     * Custom @Query #2: number of posts per category (GROUP BY).
     * Returns an interface-based projection: Spring creates a proxy exposing getCategory()/getPostCount().
     */
    @Query("""
            SELECT p.category AS category, COUNT(p) AS postCount
            FROM Post p
            GROUP BY p.category
            ORDER BY COUNT(p) DESC
            """)
    List<CategoryCount> countPostsByCategory();

    interface CategoryCount {
        Category getCategory();

        Long getPostCount();
    }
}
