package com.beans.blueprints.controller;

import com.beans.blueprints.dto.MediaResponse;
import com.beans.blueprints.service.MediaService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
public class MediaController {

    private static final String USER_HEADER = "X-User-Id";

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    /** multipart/form-data with one part named "file". */
    @PostMapping(path = "/api/posts/{postId}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MediaResponse> upload(@PathVariable("postId") Long postId,
                                                @RequestHeader(USER_HEADER) Long callerId,
                                                @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.upload(postId, callerId, file));
    }

    /** Streams the stored file. Returning a Resource also gives us HTTP Range support (video seeking). */
    @GetMapping("/api/media/{id}")
    public ResponseEntity<Resource> serve(@PathVariable("id") Long id) {
        MediaService.MediaFile file = mediaService.load(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                // content type comes from our allow-list in the DB, nosniff stops browsers from guessing otherwise
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(file.originalFileName(), StandardCharsets.UTF_8).build().toString())
                .body(file.resource());
    }
}
