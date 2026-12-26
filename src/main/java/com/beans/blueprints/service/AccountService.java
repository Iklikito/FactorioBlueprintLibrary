package com.beans.blueprints.service;

import com.beans.blueprints.entity.Media;
import com.beans.blueprints.entity.Post;
import com.beans.blueprints.entity.Review;
import com.beans.blueprints.entity.User;
import com.beans.blueprints.repository.PostRepository;
import com.beans.blueprints.repository.ReviewRepository;
import com.beans.blueprints.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Account deletion touches every kind of data, so it has its own service. All or nothing. */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final UserService userService;
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final ReviewRepository reviewRepository;
    private final FileStorageService fileStorageService;

    public AccountService(UserService userService,
                          UserRepository userRepository,
                          PostRepository postRepository,
                          ReviewRepository reviewRepository,
                          FileStorageService fileStorageService) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.reviewRepository = reviewRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public void delete(Long userId) {
        User user = userService.getEntity(userId);

        // 1) Own posts (cascades to their media rows and reviews)
        List<Post> posts = postRepository.findByAuthorId(userId);
        List<String> files = posts.stream()
                .flatMap(p -> p.getMedia().stream())
                .map(Media::getStoredFileName)
                .toList();
        postRepository.deleteAll(posts);

        // 2) Reviews written on other people's posts
        reviewRepository.deleteAll(reviewRepository.findByAuthorId(userId));

        // 3) Likes given to other people's content, keeping likeCount in sync
        for (Post post : postRepository.findByLikedById(userId)) {
            post.getLikedBy().remove(user);
            post.setLikeCount(post.getLikedBy().size());
        }
        for (Review review : reviewRepository.findByLikedById(userId)) {
            review.getLikedBy().remove(user);
            review.setLikeCount(review.getLikedBy().size());
        }

        // 4) Nothing references the user any more
        userRepository.delete(user);
        fileStorageService.deleteAfterCommit(files);
        log.info("Account deleted: userId={} posts={} files={}", userId, posts.size(), files.size());
    }
}
