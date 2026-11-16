package com.beans.blueprints.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "posts")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Category category;

    /** The blueprint string can be hundreds of KB, so it is a CLOB, not a VARCHAR(255). */
    @Lob
    @Column(nullable = false)
    private String blueprintString;

    /**
     * Denormalized copy of likedBy.size(). Kept in sync inside the transactional like/unlike methods
     * so that sorting and filtering by likes is a plain ORDER BY / WHERE on one column.
     */
    @Column(nullable = false)
    private int likeCount;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // Every association is LAZY: nothing is loaded until a service explicitly touches it.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Media> media = new ArrayList<>();

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Review> reviews = new ArrayList<>();

    /** Owning side of the many-to-many. A Set + the join table's PK guarantee one like per user. */
    @ManyToMany
    @JoinTable(name = "post_likes",
            joinColumns = @JoinColumn(name = "post_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"))
    private Set<User> likedBy = new HashSet<>();

    protected Post() {
        // required by JPA
    }

    public Post(String title, Category category, String blueprintString, User author) {
        this.title = title;
        this.category = category;
        this.blueprintString = blueprintString;
        this.author = author;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void addMedia(Media m) {
        media.add(m);
        m.setPost(this);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getBlueprintString() {
        return blueprintString;
    }

    public void setBlueprintString(String blueprintString) {
        this.blueprintString = blueprintString;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(int likeCount) {
        this.likeCount = likeCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public User getAuthor() {
        return author;
    }

    public List<Media> getMedia() {
        return media;
    }

    public List<Review> getReviews() {
        return reviews;
    }

    public Set<User> getLikedBy() {
        return likedBy;
    }
}
