package com.beans.blueprints.service;

import com.beans.blueprints.dto.CategoryCountResponse;
import com.beans.blueprints.dto.LikeResponse;
import com.beans.blueprints.dto.PageResponse;
import com.beans.blueprints.dto.PostRequest;
import com.beans.blueprints.dto.PostResponse;
import com.beans.blueprints.dto.PostSummaryResponse;
import com.beans.blueprints.entity.Category;
import com.beans.blueprints.entity.Media;
import com.beans.blueprints.entity.Post;
import com.beans.blueprints.entity.User;
import com.beans.blueprints.exception.BadRequestException;
import com.beans.blueprints.exception.ForbiddenException;
import com.beans.blueprints.exception.ResourceNotFoundException;
import com.beans.blueprints.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class PostService {

    private static final Logger log = LoggerFactory.getLogger(PostService.class);

    private static final Set<String> SORTABLE_PROPERTIES = new TreeSet<>(Set.of("id", "title", "category", "likeCount", "createdAt"));

    private final PostRepository postRepository;
    private final UserService userService;
    private final FileStorageService fileStorageService;

    public PostService(PostRepository postRepository,
                       UserService userService,
                       FileStorageService fileStorageService) {
        this.postRepository = postRepository;
        this.userService = userService;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public PostResponse create(Long callerId, PostRequest request) {
        User author = userService.getEntity(callerId);
        Post post = new Post(request.title().trim(), request.category(), request.blueprintString(), author);
        Post saved = postRepository.save(post);
        log.info("Post created: id={} authorId={} category={}", saved.getId(), callerId, saved.getCategory());
        return PostResponse.from(saved);
    }

    /**
     * Mapping to DTOs happens INSIDE the transaction: lazy fields (author, media) can only be read
     * while the persistence context is open. open-in-view is off, so this is the only place they load.
     */
    @Transactional(readOnly = true)
    public PostResponse get(Long id) {
        return PostResponse.from(findPost(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<PostSummaryResponse> search(Category category, String author, String title,
                                                    Integer minLikes, Pageable pageable) {
        validateSort(pageable);

        // Blank filters mean "no filter": translate them to null so the query's "IS NULL" branch applies.
        String authorFilter = blankToNull(author);
        String titleFilter = blankToNull(title);

        return PageResponse.of(
                postRepository.search(category, authorFilter, titleFilter, minLikes, pageable)
                        .map(PostSummaryResponse::from));
    }

    @Transactional
    public PostResponse update(Long id, Long callerId, PostRequest request) {
        Post post = findPost(id);
        requireOwner(post, callerId);

        post.setTitle(request.title().trim());
        post.setCategory(request.category());
        post.setBlueprintString(request.blueprintString());
        // No save() call needed: the entity is managed, so Hibernate's dirty checking flushes the UPDATE on commit.
        log.info("Post updated: id={} by userId={}", id, callerId);
        return PostResponse.from(post);
    }

    @Transactional
    public void delete(Long id, Long callerId) {
        Post post = findPost(id);
        requireOwner(post, callerId);

        List<String> filesOnDisk = post.getMedia().stream().map(Media::getStoredFileName).toList();
        postRepository.delete(post); // cascades to media rows and reviews
        log.info("Post deleted: id={} by userId={} mediaFiles={}", id, callerId, filesOnDisk.size());
        fileStorageService.deleteAfterCommit(filesOnDisk);
    }

    @Transactional
    public LikeResponse like(Long id, Long callerId) {
        Post post = findPost(id);
        User user = userService.getEntity(callerId);

        // Set.add returns false if the user already liked it, so a repeated POST is harmless (idempotent).
        if (post.getLikedBy().add(user)) {
            post.setLikeCount(post.getLikedBy().size());
        }
        log.debug("Post {} liked by user {} (likes={})", id, callerId, post.getLikeCount());
        return new LikeResponse(post.getId(), post.getLikeCount(), true);
    }

    @Transactional
    public LikeResponse unlike(Long id, Long callerId) {
        Post post = findPost(id);
        User user = userService.getEntity(callerId);

        if (post.getLikedBy().remove(user)) {
            post.setLikeCount(post.getLikedBy().size());
        }
        log.debug("Post {} unliked by user {} (likes={})", id, callerId, post.getLikeCount());
        return new LikeResponse(post.getId(), post.getLikeCount(), false);
    }

    @Transactional(readOnly = true)
    public List<CategoryCountResponse> countByCategory() {
        return postRepository.countPostsByCategory().stream()
                .map(c -> new CategoryCountResponse(c.getCategory(), c.getPostCount()))
                .toList();
    }

    private Post findPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post", id));
    }

    private void requireOwner(Post post, Long callerId) {
        if (!post.getAuthor().getId().equals(callerId)) {
            log.warn("Forbidden: user {} tried to modify post {} owned by {}", callerId, post.getId(), post.getAuthor().getId());
            throw new ForbiddenException("error.forbidden.post.modify");
        }
    }

    /**
     * Whitelist of sortable properties: unknown ones give a clean 400 instead of a 500, and clients
     * cannot sort by the huge blueprintString column.
     */
    private static void validateSort(Pageable pageable) {
        pageable.getSort().forEach(order -> {
            if (!SORTABLE_PROPERTIES.contains(order.getProperty())) {
                throw new BadRequestException("error.sort.invalid",
                        order.getProperty(), String.join(", ", SORTABLE_PROPERTIES));
            }
        });
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
