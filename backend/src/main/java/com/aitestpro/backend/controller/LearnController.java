package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.learn.LearnCatalogPageResponse;
import com.aitestpro.backend.dto.learn.LearnCommentRequest;
import com.aitestpro.backend.dto.learn.LearnEngagementResponse;
import com.aitestpro.backend.dto.learn.LearnLessonResponse;
import com.aitestpro.backend.dto.learn.LearnProgressRequest;
import com.aitestpro.backend.dto.learn.LearnProgressResponse;
import com.aitestpro.backend.dto.learn.LearnVideoRequest;
import com.aitestpro.backend.service.LearnService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/learn")
public class LearnController {

    private final LearnService learnService;

    public LearnController(LearnService learnService) {
        this.learnService = learnService;
    }

    @GetMapping("/catalog")
    public List<LearnLessonResponse> catalog() {
        return learnService.catalog();
    }

    @GetMapping("/catalog/page")
    public LearnCatalogPageResponse catalogPage(
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "28") int limit
    ) {
        return learnService.catalogPage(offset, limit);
    }

    @PostMapping("/catalog/more")
    public LearnCatalogPageResponse loadMore(
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "10") int count
    ) {
        return learnService.loadMoreVideos(offset, count);
    }

    @PostMapping("/videos")
    public ResponseEntity<LearnLessonResponse> createVideo(@Valid @RequestBody LearnVideoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(learnService.createVideo(request));
    }

    @PutMapping("/videos/{id}")
    public LearnLessonResponse updateVideo(
            @PathVariable long id,
            @Valid @RequestBody LearnVideoRequest request
    ) {
        return learnService.updateVideo(id, request);
    }

    @DeleteMapping("/videos/{id}")
    public ResponseEntity<Void> deleteVideo(@PathVariable long id) {
        learnService.deleteVideo(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/videos/{id}/move")
    public List<LearnLessonResponse> moveVideo(
            @PathVariable long id,
            @RequestParam String direction
    ) {
        return learnService.moveVideo(id, direction);
    }

    @GetMapping("/progress")
    public LearnProgressResponse progress() {
        return learnService.progress();
    }

    @PostMapping("/lessons/{lessonKey}/progress")
    public LearnProgressResponse updateProgress(
            @PathVariable String lessonKey,
            @Valid @RequestBody LearnProgressRequest request
    ) {
        return learnService.updateProgress(lessonKey, request);
    }

    @GetMapping("/lessons/{lessonKey}/engagement")
    public LearnEngagementResponse engagement(@PathVariable String lessonKey) {
        return learnService.engagement(lessonKey);
    }

    @PostMapping("/lessons/{lessonKey}/like")
    public LearnEngagementResponse toggleLike(@PathVariable String lessonKey) {
        return learnService.toggleLike(lessonKey);
    }

    @PostMapping("/lessons/{lessonKey}/comments")
    public LearnEngagementResponse addComment(
            @PathVariable String lessonKey,
            @Valid @RequestBody LearnCommentRequest request
    ) {
        return learnService.addComment(lessonKey, request);
    }

    @DeleteMapping("/lessons/{lessonKey}/comments/{commentId}")
    public ResponseEntity<LearnEngagementResponse> deleteComment(
            @PathVariable String lessonKey,
            @PathVariable long commentId
    ) {
        return ResponseEntity.ok(learnService.deleteComment(lessonKey, commentId));
    }
}
