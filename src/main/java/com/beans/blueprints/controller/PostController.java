package com.beans.blueprints.controller;

import com.beans.blueprints.dto.CategoryCountResponse;
import com.beans.blueprints.dto.LikeResponse;
import com.beans.blueprints.dto.PageResponse;
import com.beans.blueprints.dto.PostRequest;
import com.beans.blueprints.dto.PostResponse;
import com.beans.blueprints.dto.PostSummaryResponse;
import com.beans.blueprints.entity.Category;
import com.beans.blueprints.service.PostService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    /** Simplified authentication (see README): the caller says who they are in this header. */
    private static final String USER_HEADER = "X-User-Id";

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    public ResponseEntity<PostResponse> create(@RequestHeader(USER_HEADER) Long callerId,
                                               @Valid @RequestBody PostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.create(callerId, request));
    }

    /**
     * Search + pagination + sorting. Spring builds the Pageable from ?page=0&size=10&sort=likeCount,desc.
     * Examples: /api/posts?category=TRAINS&minLikes=2&title=train&sort=likeCount,desc&page=0&size=5
     */
    @GetMapping
    public PageResponse<PostSummaryResponse> search(
            @RequestParam(name = "category", required = false) Category category,
            @RequestParam(name = "author", required = false) String author,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "minLikes", required = false) Integer minLikes,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return postService.search(category, author, title, minLikes, pageable);
    }

    /** Custom @Query #2 (GROUP BY). A literal path segment wins over /{id}, so no clash. */
    @GetMapping("/stats/categories")
    public List<CategoryCountResponse> categoryStats() {
        return postService.countByCategory();
    }

    @GetMapping("/{id}")
    public PostResponse get(@PathVariable("id") Long id) {
        return postService.get(id);
    }

    @PutMapping("/{id}")
    public PostResponse update(@PathVariable("id") Long id,
                               @RequestHeader(USER_HEADER) Long callerId,
                               @Valid @RequestBody PostRequest request) {
        return postService.update(id, callerId, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id,
                                       @RequestHeader(USER_HEADER) Long callerId) {
        postService.delete(id, callerId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/likes")
    public LikeResponse like(@PathVariable("id") Long id, @RequestHeader(USER_HEADER) Long callerId) {
        return postService.like(id, callerId);
    }

    @DeleteMapping("/{id}/likes")
    public LikeResponse unlike(@PathVariable("id") Long id, @RequestHeader(USER_HEADER) Long callerId) {
        return postService.unlike(id, callerId);
    }
}
