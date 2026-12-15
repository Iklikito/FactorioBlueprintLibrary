package com.beans.blueprints.service;

import com.beans.blueprints.dto.MediaResponse;
import com.beans.blueprints.entity.Media;
import com.beans.blueprints.entity.Post;
import com.beans.blueprints.exception.ForbiddenException;
import com.beans.blueprints.exception.ResourceNotFoundException;
import com.beans.blueprints.repository.MediaRepository;
import com.beans.blueprints.repository.PostRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class MediaService {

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
            throw new ForbiddenException("You can only attach media to your own posts");
        }

        // 1) bytes to disk (validates type/emptiness first), 2) metadata to the DB.
        FileStorageService.StoredFile stored = fileStorageService.store(file);
        fileStorageService.deleteIfTransactionRollsBack(stored.storedFileName());

        Media media = new Media(stored.originalFileName(), stored.storedFileName(), stored.contentType(), stored.size());
        post.addMedia(media);
        return MediaResponse.from(mediaRepository.save(media));
    }

    @Transactional
    public void delete(Long mediaId, Long callerId) {
        Media media = mediaRepository.findById(mediaId)
                .orElseThrow(() -> new ResourceNotFoundException("Media", mediaId));
        Post post = media.getPost();
        if (!post.getAuthor().getId().equals(callerId)) {
            throw new ForbiddenException("You can only delete media from your own posts");
        }
        post.getMedia().remove(media); // orphanRemoval deletes the row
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
