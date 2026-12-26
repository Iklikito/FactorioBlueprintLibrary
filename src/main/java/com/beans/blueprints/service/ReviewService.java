package com.beans.blueprints.service;

import com.beans.blueprints.dto.LikeResponse;
import com.beans.blueprints.dto.PageResponse;
import com.beans.blueprints.dto.ReviewRequest;
import com.beans.blueprints.dto.ReviewResponse;
import com.beans.blueprints.entity.Post;
import com.beans.blueprints.entity.Review;
import com.beans.blueprints.entity.User;
import com.beans.blueprints.exception.BadRequestException;
import com.beans.blueprints.exception.ForbiddenException;
import com.beans.blueprints.exception.ResourceNotFoundException;
import com.beans.blueprints.repository.PostRepository;
import com.beans.blueprints.repository.ReviewRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.TreeSet;

@Service
public class ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);

    private static final Set<String> SORTABLE_PROPERTIES = new TreeSet<>(Set.of("id", "likeCount", "createdAt"));

    private final ReviewRepository reviewRepository;
    private final PostRepository postRepository;
    private final UserService userService;

    public ReviewService(ReviewRepository reviewRepository,
                         PostRepository postRepository,
                         UserService userService) {
        this.reviewRepository = reviewRepository;
        this.postRepository = postRepository;
        this.userService = userService;
    }

    @Transactional
    public ReviewResponse create(Long postId, Long callerId, ReviewRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post", postId));
        User author = userService.getEntity(callerId);

        Review review = new Review(request.text().trim(), author, post);
        Review saved = reviewRepository.save(review);
        log.info("Review created: id={} postId={} authorId={}", saved.getId(), postId, callerId);
        return ReviewResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listByPost(Long postId, Pageable pageable) {
        validateSort(pageable);
        if (!postRepository.existsById(postId)) {
            throw new ResourceNotFoundException("Post", postId);
        }
        return PageResponse.of(reviewRepository.findByPostId(postId, pageable).map(ReviewResponse::from));
    }

    @Transactional
    public ReviewResponse update(Long id, Long callerId, ReviewRequest request) {
        Review review = findReview(id);
        requireOwner(review, callerId);

        review.setText(request.text().trim());
        log.info("Review updated: id={} by userId={}", id, callerId);
        return ReviewResponse.from(review);
    }

    @Transactional(readOnly = true)
    public ReviewResponse get(Long id) {
        return ReviewResponse.from(findReview(id));
    }

    @Transactional
    public void delete(Long id, Long callerId) {
        Review review = findReview(id);
        requireOwner(review, callerId);
        reviewRepository.delete(review);
        log.info("Review deleted: id={} by userId={}", id, callerId);
    }

    @Transactional
    public LikeResponse like(Long id, Long callerId) {
        Review review = findReview(id);
        User user = userService.getEntity(callerId);

        if (review.getLikedBy().add(user)) {
            review.setLikeCount(review.getLikedBy().size());
        }
        log.debug("Review {} liked by user {} (likes={})", id, callerId, review.getLikeCount());
        return new LikeResponse(review.getId(), review.getLikeCount(), true);
    }

    @Transactional
    public LikeResponse unlike(Long id, Long callerId) {
        Review review = findReview(id);
        User user = userService.getEntity(callerId);

        if (review.getLikedBy().remove(user)) {
            review.setLikeCount(review.getLikedBy().size());
        }
        log.debug("Review {} unliked by user {} (likes={})", id, callerId, review.getLikeCount());
        return new LikeResponse(review.getId(), review.getLikeCount(), false);
    }

    /** Whitelist of sortable properties: unknown ones give a clean 400 instead of a 500. */
    private static void validateSort(Pageable pageable) {
        pageable.getSort().forEach(order -> {
            if (!SORTABLE_PROPERTIES.contains(order.getProperty())) {
                throw new BadRequestException("error.sort.invalid",
                        order.getProperty(), String.join(", ", SORTABLE_PROPERTIES));
            }
        });
    }

    private Review findReview(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review", id));
    }

    private void requireOwner(Review review, Long callerId) {
        if (!review.getAuthor().getId().equals(callerId)) {
            log.warn("Forbidden: user {} tried to modify review {} owned by {}", callerId, review.getId(), review.getAuthor().getId());
            throw new ForbiddenException("error.forbidden.review.modify");
        }
    }
}
