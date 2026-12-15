package com.beans.blueprints.controller;

import com.beans.blueprints.dto.CategoryCountResponse;
import com.beans.blueprints.dto.LikeResponse;
import com.beans.blueprints.dto.PageResponse;
import com.beans.blueprints.dto.PostRequest;
import com.beans.blueprints.dto.PostResponse;
import com.beans.blueprints.dto.PostSummaryResponse;
import com.beans.blueprints.entity.Category;
import com.beans.blueprints.security.AppUserDetails;
import com.beans.blueprints.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @Operation(summary = "Create a blueprint post")
    @SecurityRequirement(name = "basicAuth")
    @PostMapping
    public ResponseEntity<PostResponse> create(@AuthenticationPrincipal AppUserDetails caller,
                                               @Valid @RequestBody PostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.create(caller.getId(), request));
    }

    /**
     * Search + pagination + sorting. Spring builds the Pageable from ?page=0&size=10&sort=likeCount,desc.
     * Examples: /api/posts?category=TRAINS&minLikes=2&title=train&sort=likeCount,desc&page=0&size=5
     */
    @Operation(summary = "Search, sort and page posts")
    @GetMapping
    public PageResponse<PostSummaryResponse> search(
            @RequestParam(name = "category", required = false) Category category,
            @RequestParam(name = "author", required = false) String author,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "minLikes", required = false) Integer minLikes,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return postService.search(category, author, title, minLikes, pageable);
    }

    /** Custom @Query #2 (GROUP BY). A literal path segment wins over /{id}, so no clash. */
    @Operation(summary = "Count posts per category")
    @GetMapping("/stats/categories")
    public List<CategoryCountResponse> categoryStats() {
        return postService.countByCategory();
    }

    @Operation(summary = "Get a post")
    @GetMapping("/{id}")
    public PostResponse get(@PathVariable("id") Long id) {
        return postService.get(id);
    }

    @Operation(summary = "Edit your post")
    @SecurityRequirement(name = "basicAuth")
    @PutMapping("/{id}")
    public PostResponse update(@PathVariable("id") Long id,
                               @AuthenticationPrincipal AppUserDetails caller,
                               @Valid @RequestBody PostRequest request) {
        return postService.update(id, caller.getId(), request);
    }

    @Operation(summary = "Delete your post")
    @SecurityRequirement(name = "basicAuth")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id,
                                       @AuthenticationPrincipal AppUserDetails caller) {
        postService.delete(id, caller.getId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Like a post")
    @SecurityRequirement(name = "basicAuth")
    @PostMapping("/{id}/likes")
    public LikeResponse like(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails caller) {
        return postService.like(id, caller.getId());
    }

    @Operation(summary = "Remove your like from a post")
    @SecurityRequirement(name = "basicAuth")
    @DeleteMapping("/{id}/likes")
    public LikeResponse unlike(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails caller) {
        return postService.unlike(id, caller.getId());
    }
}
