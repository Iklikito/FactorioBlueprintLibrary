package com.beans.blueprints.service;

import com.beans.blueprints.dto.MediaResponse;
import com.beans.blueprints.entity.Media;
import com.beans.blueprints.entity.Post;
import com.beans.blueprints.exception.ForbiddenException;
import com.beans.blueprints.exception.ResourceNotFoundException;
import com.beans.blueprints.repository.MediaRepository;
import com.beans.blueprints.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class MediaService {

    private static final Logger log = LoggerFactory.getLogger(MediaService.class);

    private final MediaRepository mediaRepository;
    private final PostRepository postRepository;
    private final FileStorageService fileStorageService;

    public MediaService(MediaRepository mediaRepository,
                        PostRepository postRepository,
                        FileStorageService fileStorageService) {
        this.mediaRepository = mediaRepository;
        this.postRepository = postRepository;
        this.fileStorageService = fileStorageService;
    }

    /** What the controller needs to stream a file back. */
    public record MediaFile(Resource resource, String contentType, String originalFileName) {
    }

    @Transactional
    public MediaResponse upload(Long postId, Long callerId, MultipartFile file) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post", postId));
        if (!post.getAuthor().getId().equals(callerId)) {
            log.warn("Forbidden: user {} tried to attach media to post {} owned by {}", callerId, postId, post.getAuthor().getId());
            throw new ForbiddenException("error.forbidden.media.attach");
        }

        // 1) bytes to disk (validates type/emptiness first), 2) metadata to the DB.
        FileStorageService.StoredFile stored = fileStorageService.store(file);
        fileStorageService.deleteIfTransactionRollsBack(stored.storedFileName());

        Media media = new Media(stored.originalFileName(), stored.storedFileName(), stored.contentType(), stored.size());
        post.addMedia(media);
        Media saved = mediaRepository.save(media);
        log.info("Media uploaded: id={} postId={} userId={} type={} bytes={}",
                saved.getId(), postId, callerId, stored.contentType(), stored.size());
        return MediaResponse.from(saved);
    }

    @Transactional
    public void delete(Long mediaId, Long callerId) {
        Media media = mediaRepository.findById(mediaId)
                .orElseThrow(() -> new ResourceNotFoundException("Media", mediaId));
        Post post = media.getPost();
        if (!post.getAuthor().getId().equals(callerId)) {
            log.warn("Forbidden: user {} tried to delete media {} of post {}", callerId, mediaId, post.getId());
            throw new ForbiddenException("error.forbidden.media.delete");
        }
        post.getMedia().remove(media); // orphanRemoval deletes the row
        log.info("Media deleted: id={} postId={} by userId={}", mediaId, post.getId(), callerId);
        fileStorageService.deleteAfterCommit(List.of(media.getStoredFileName()));
    }

    @Transactional(readOnly = true)
    public MediaFile load(Long mediaId) {
        Media media = mediaRepository.findById(mediaId)
                .orElseThrow(() -> new ResourceNotFoundException("Media", mediaId));
        Resource resource = fileStorageService.load(media.getStoredFileName());
        return new MediaFile(resource, media.getContentType(), media.getOriginalFileName());
    }
}
