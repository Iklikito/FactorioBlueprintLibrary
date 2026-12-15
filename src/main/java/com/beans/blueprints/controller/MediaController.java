package com.beans.blueprints.controller;

import com.beans.blueprints.dto.MediaResponse;
import com.beans.blueprints.security.AppUserDetails;
import com.beans.blueprints.service.MediaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    /** multipart/form-data with one part named "file". */
    @Operation(summary = "Upload media to your post")
    @SecurityRequirement(name = "basicAuth")
    @PostMapping(path = "/api/posts/{postId}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MediaResponse> upload(@PathVariable("postId") Long postId,
                                                @AuthenticationPrincipal AppUserDetails caller,
                                                @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.upload(postId, caller.getId(), file));
    }

    @Operation(summary = "Delete media from your post")
    @SecurityRequirement(name = "basicAuth")
    @DeleteMapping("/api/media/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id,
                                       @AuthenticationPrincipal AppUserDetails caller) {
        mediaService.delete(id, caller.getId());
        return ResponseEntity.noContent().build();
    }

    /** Streams the stored file. Returning a Resource also gives us HTTP Range support (video seeking). */
    @Operation(summary = "Download a media file")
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
