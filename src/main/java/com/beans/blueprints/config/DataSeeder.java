package com.beans.blueprints.config;

import com.beans.blueprints.entity.Category;
import com.beans.blueprints.entity.Post;
import com.beans.blueprints.entity.Review;
import com.beans.blueprints.entity.User;
import com.beans.blueprints.repository.PostRepository;
import com.beans.blueprints.repository.ReviewRepository;
import com.beans.blueprints.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inserts demo data on first start only (the DB file persists, so we check for existing users).
 * Demo accounts: alice / bob, both with password "password123".
 * The blueprint strings are placeholders that satisfy the validation pattern; they are not importable in-game.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final String FAKE_BLUEPRINT =
            "0eNpVjk0KwjAQha8y9RT3Q4k4mYoXk1oqqYVJQkvB3t1UEXdv5vve/AwA5hX7wU0Gp/0NKJcXpLIo9BfYAFh4WTc1YtrxIoSQFTzxXzDG7y5Mie+bfLpTa+X2P0MM";

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      PostRepository postRepository,
                      ReviewRepository reviewRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User alice = userRepository.save(new User("alice", "alice@example.com", passwordEncoder.encode("password123")));
        User bob = userRepository.save(new User("bob", "bob@example.com", passwordEncoder.encode("password123")));

        Post smelting = new Post("Compact 48-furnace steel column", Category.SMELTING, FAKE_BLUEPRINT, alice);
        smelting.getLikedBy().add(bob);
        smelting.setLikeCount(smelting.getLikedBy().size());

        Post trains = new Post("Four-lane train stop with fluid loading", Category.TRAINS, FAKE_BLUEPRINT, alice);
        trains.getLikedBy().add(alice);
        trains.getLikedBy().add(bob);
        trains.setLikeCount(trains.getLikedBy().size());

        Post oil = new Post("Early-game oil outpost", Category.OIL, FAKE_BLUEPRINT, bob);

        postRepository.save(smelting);
        postRepository.save(trains);
        postRepository.save(oil);

        Review review = new Review("Works great with stack inserters, thanks!", bob, trains);
        review.getLikedBy().add(alice);
        review.setLikeCount(review.getLikedBy().size());
        reviewRepository.save(review);
    }
}
