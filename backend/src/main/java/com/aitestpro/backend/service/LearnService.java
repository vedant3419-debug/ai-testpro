package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.LearnLessonComment;
import com.aitestpro.backend.domain.LearnLessonLike;
import com.aitestpro.backend.domain.LearnLessonProgress;
import com.aitestpro.backend.domain.LearnVideo;
import com.aitestpro.backend.domain.LearnVideoLibraryItem;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.dto.learn.LearnCatalogPageResponse;
import com.aitestpro.backend.dto.learn.LearnCommentRequest;
import com.aitestpro.backend.dto.learn.LearnCommentResponse;
import com.aitestpro.backend.dto.learn.LearnEngagementResponse;
import com.aitestpro.backend.dto.learn.LearnLessonResponse;
import com.aitestpro.backend.dto.learn.LearnProgressRequest;
import com.aitestpro.backend.dto.learn.LearnProgressResponse;
import com.aitestpro.backend.dto.learn.LearnVideoRequest;
import com.aitestpro.backend.repository.LearnLessonCommentRepository;
import com.aitestpro.backend.repository.LearnLessonLikeRepository;
import com.aitestpro.backend.repository.LearnLessonProgressRepository;
import com.aitestpro.backend.repository.LearnVideoLibraryRepository;
import com.aitestpro.backend.repository.LearnVideoRepository;
import com.aitestpro.backend.service.learn.LearnCatalog;
import com.aitestpro.backend.service.learn.YouTubeLearnSource;
import com.aitestpro.backend.service.learn.YoutubeUrlParser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class LearnService {

    public static final int DEFAULT_PAGE_SIZE = 28;
    public static final int MORE_PAGE_SIZE = 10;

    private final ProjectAccessService projectAccessService;
    private final LearnLessonLikeRepository likeRepository;
    private final LearnLessonCommentRepository commentRepository;
    private final LearnLessonProgressRepository progressRepository;
    private final LearnVideoRepository videoRepository;
    private final LearnVideoLibraryRepository libraryRepository;
    private final YouTubeLearnSource youTubeLearnSource;

    public LearnService(
            ProjectAccessService projectAccessService,
            LearnLessonLikeRepository likeRepository,
            LearnLessonCommentRepository commentRepository,
            LearnLessonProgressRepository progressRepository,
            LearnVideoRepository videoRepository,
            LearnVideoLibraryRepository libraryRepository,
            YouTubeLearnSource youTubeLearnSource
    ) {
        this.projectAccessService = projectAccessService;
        this.likeRepository = likeRepository;
        this.commentRepository = commentRepository;
        this.progressRepository = progressRepository;
        this.videoRepository = videoRepository;
        this.libraryRepository = libraryRepository;
        this.youTubeLearnSource = youTubeLearnSource;
    }

    @Transactional(readOnly = true)
    public List<LearnLessonResponse> catalog() {
        projectAccessService.requireCurrentUser();
        return buildMergedCatalog();
    }

    @Transactional(readOnly = true)
    public LearnCatalogPageResponse catalogPage(int offset, int limit) {
        projectAccessService.requireCurrentUser();
        return sliceCatalog(Math.max(0, offset), Math.max(1, Math.min(limit, 50)), null);
    }

    /**
     * Load the next page of unique videos. When the library is exhausted, discovers more
     * real YouTube software-testing videos, stores them in MySQL, then returns the page.
     */
    @Transactional
    public LearnCatalogPageResponse loadMoreVideos(int offset, int count) {
        projectAccessService.requireCurrentUser();
        int safeOffset = Math.max(0, offset);
        int safeCount = count <= 0 ? MORE_PAGE_SIZE : Math.min(count, 50);

        List<LearnLessonResponse> all = buildMergedCatalog();
        int remaining = Math.max(0, all.size() - safeOffset);
        if (remaining < safeCount) {
            int needed = safeCount - remaining + 5;
            int added = expandLibraryFromYouTube(needed);
            if (added > 0) {
                all = buildMergedCatalog();
            }
        }

        LearnCatalogPageResponse page = sliceCatalog(safeOffset, safeCount, null);
        if (page.getReturned() == 0) {
            return new LearnCatalogPageResponse(
                    List.of(),
                    safeOffset,
                    safeCount,
                    page.getTotalCount(),
                    false,
                    "No additional videos available right now. Try again later."
            );
        }
        return page;
    }

    private LearnCatalogPageResponse sliceCatalog(int offset, int limit, String message) {
        List<LearnLessonResponse> all = buildMergedCatalog();
        int total = all.size();
        if (offset >= total) {
            return new LearnCatalogPageResponse(List.of(), offset, limit, total, false, message);
        }
        int end = Math.min(offset + limit, total);
        List<LearnLessonResponse> slice = new ArrayList<>(all.subList(offset, end));
        boolean hasMore = end < total;
        return new LearnCatalogPageResponse(slice, offset, limit, total, hasMore, message);
    }

    private int expandLibraryFromYouTube(int desired) {
        Set<String> known = new HashSet<>();
        for (LearnCatalog lesson : LearnCatalog.values()) {
            if (lesson.getYoutubeVideoId() != null) {
                known.add(lesson.getYoutubeVideoId());
            }
            if (lesson.getThumbnailVideoId() != null) {
                known.add(lesson.getThumbnailVideoId());
            }
        }
        for (LearnVideoLibraryItem item : libraryRepository.findAll()) {
            known.add(item.getYoutubeVideoId());
        }
        List<YouTubeLearnSource.DiscoveredVideo> found = youTubeLearnSource.searchUnique(desired, known);
        int maxOrder = libraryRepository.findMaxSortOrder() == null ? 0 : libraryRepository.findMaxSortOrder();
        int added = 0;
        for (YouTubeLearnSource.DiscoveredVideo video : found) {
            if (libraryRepository.existsByYoutubeVideoId(video.videoId())) {
                continue;
            }
            LearnVideoLibraryItem item = new LearnVideoLibraryItem("yt_" + video.videoId(), video.videoId());
            item.setTitle(trim(video.title(), 300));
            item.setDescription(trim(video.description(), 1000));
            item.setSectionKey(video.sectionKey());
            item.setSectionTitle(video.sectionTitle());
            item.setSortOrder(++maxOrder);
            item.setSource(video.source());
            item.setKind("VIDEO");
            libraryRepository.save(item);
            known.add(video.videoId());
            added++;
        }
        return added;
    }

    private static String trim(String value, int max) {
        if (value == null) {
            return "";
        }
        String v = value.trim();
        return v.length() <= max ? v : v.substring(0, max);
    }

    @Transactional
    public LearnLessonResponse createVideo(LearnVideoRequest request) {
        User user = projectAccessService.requireCurrentUser();
        LearnVideo video = new LearnVideo(user);
        applyRequest(video, request);
        String sectionKey = normalize(request.getSectionKey(), "custom");
        Integer maxOrder = videoRepository.findMaxSortOrder(sectionKey);
        video.setSortOrder((maxOrder == null ? 0 : maxOrder) + 1);
        LearnVideo saved = videoRepository.save(video);
        return new LearnLessonResponse(saved, displayOrderForCustom(saved));
    }

    @Transactional
    public LearnLessonResponse updateVideo(long id, LearnVideoRequest request) {
        User user = projectAccessService.requireCurrentUser();
        LearnVideo video = videoRepository.findByIdAndCreatedById(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Video not found."));
        String oldSection = video.getSectionKey();
        applyRequest(video, request);
        if (!oldSection.equals(video.getSectionKey())) {
            Integer maxOrder = videoRepository.findMaxSortOrder(video.getSectionKey());
            video.setSortOrder((maxOrder == null ? 0 : maxOrder) + 1);
        }
        return new LearnLessonResponse(videoRepository.save(video), displayOrderForCustom(video));
    }

    @Transactional
    public void deleteVideo(long id) {
        User user = projectAccessService.requireCurrentUser();
        LearnVideo video = videoRepository.findByIdAndCreatedById(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Video not found."));
        String lessonKey = video.lessonKey();
        progressRepository.findByUserIdAndLessonKey(user.getId(), lessonKey)
                .ifPresent(progressRepository::delete);
        videoRepository.delete(video);
    }

    @Transactional
    public List<LearnLessonResponse> moveVideo(long id, String direction) {
        User user = projectAccessService.requireCurrentUser();
        LearnVideo video = videoRepository.findByIdAndCreatedById(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Video not found."));
        List<LearnVideo> siblings = videoRepository.findBySectionKeyOrderBySortOrderAscIdAsc(video.getSectionKey());
        int index = -1;
        for (int i = 0; i < siblings.size(); i++) {
            if (siblings.get(i).getId().equals(id)) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return buildMergedCatalog();
        }
        boolean up = "UP".equalsIgnoreCase(direction);
        int swapWith = up ? index - 1 : index + 1;
        if (swapWith < 0 || swapWith >= siblings.size()) {
            return buildMergedCatalog();
        }
        LearnVideo other = siblings.get(swapWith);
        int tmp = video.getSortOrder();
        video.setSortOrder(other.getSortOrder());
        other.setSortOrder(tmp);
        // Ensure unique-ish order if both somehow equal
        if (video.getSortOrder() == other.getSortOrder()) {
            video.setSortOrder(index);
            other.setSortOrder(swapWith);
        }
        videoRepository.save(video);
        videoRepository.save(other);
        return buildMergedCatalog();
    }

    @Transactional(readOnly = true)
    public LearnProgressResponse progress() {
        User user = projectAccessService.requireCurrentUser();
        return buildProgress(user.getId());
    }

    @Transactional
    public LearnProgressResponse updateProgress(String lessonKey, LearnProgressRequest request) {
        User user = projectAccessService.requireCurrentUser();
        requireLessonKey(lessonKey);
        String status = request.getStatus() == null ? "" : request.getStatus().trim().toUpperCase(Locale.ROOT);
        LearnLessonProgress row = progressRepository.findByUserIdAndLessonKey(user.getId(), lessonKey)
                .orElseGet(() -> new LearnLessonProgress(user, lessonKey));
        if (LearnLessonProgress.COMPLETED.equals(status)) {
            row.markCompleted();
        } else if (LearnLessonProgress.STARTED.equals(status)) {
            row.markOpened();
        } else {
            throw new BusinessException("status must be STARTED or COMPLETED");
        }
        progressRepository.save(row);
        return buildProgress(user.getId());
    }

    @Transactional(readOnly = true)
    public LearnEngagementResponse engagement(String lessonKey) {
        User user = projectAccessService.requireCurrentUser();
        requireLessonKey(lessonKey);
        return buildEngagement(lessonKey, user.getId());
    }

    @Transactional
    public LearnEngagementResponse toggleLike(String lessonKey) {
        User user = projectAccessService.requireCurrentUser();
        requireLessonKey(lessonKey);
        likeRepository.findByLessonKeyAndUserId(lessonKey, user.getId())
                .ifPresentOrElse(
                        likeRepository::delete,
                        () -> likeRepository.save(new LearnLessonLike(lessonKey, user))
                );
        return buildEngagement(lessonKey, user.getId());
    }

    @Transactional
    public LearnEngagementResponse addComment(String lessonKey, LearnCommentRequest request) {
        User user = projectAccessService.requireCurrentUser();
        requireLessonKey(lessonKey);
        String body = request.getBody() == null ? "" : request.getBody().trim();
        if (body.isBlank()) {
            throw new BusinessException("Comment cannot be empty.");
        }
        if (body.length() > 1000) {
            throw new BusinessException("Comment is too long (max 1000 characters).");
        }
        commentRepository.save(new LearnLessonComment(lessonKey, user, body));
        return buildEngagement(lessonKey, user.getId());
    }

    @Transactional
    public LearnEngagementResponse deleteComment(String lessonKey, long commentId) {
        User user = projectAccessService.requireCurrentUser();
        requireLessonKey(lessonKey);
        LearnLessonComment comment = commentRepository.findByIdAndUserId(commentId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found."));
        if (!lessonKey.equals(comment.getLessonKey())) {
            throw new BusinessException("Comment does not belong to this lesson.");
        }
        commentRepository.delete(comment);
        return buildEngagement(lessonKey, user.getId());
    }

    private List<LearnLessonResponse> buildMergedCatalog() {
        List<LearnLessonResponse> out = new ArrayList<>();
        Set<String> seenYoutube = new HashSet<>();
        Set<String> seenKeys = new HashSet<>();
        for (LearnCatalog lesson : LearnCatalog.allOrdered()) {
            out.add(new LearnLessonResponse(lesson));
            seenKeys.add(lesson.getKey());
            if (lesson.getYoutubeVideoId() != null && !lesson.getYoutubeVideoId().isBlank()) {
                seenYoutube.add(lesson.getYoutubeVideoId());
            }
            if (lesson.getThumbnailVideoId() != null && !lesson.getThumbnailVideoId().isBlank()) {
                seenYoutube.add(lesson.getThumbnailVideoId());
            }
        }
        int order = out.isEmpty() ? 0 : out.get(out.size() - 1).getOrder();
        for (LearnVideoLibraryItem item : libraryRepository.findAllByOrderBySortOrderAscIdAsc()) {
            if (seenYoutube.contains(item.getYoutubeVideoId()) || seenKeys.contains(item.lessonKey())) {
                continue;
            }
            order++;
            out.add(new LearnLessonResponse(item, order));
            seenYoutube.add(item.getYoutubeVideoId());
            seenKeys.add(item.lessonKey());
        }
        for (LearnVideo video : videoRepository.findAllByOrderBySectionKeyAscSortOrderAscIdAsc()) {
            if (seenKeys.contains(video.lessonKey())) {
                continue;
            }
            if (video.getYoutubeVideoId() != null && seenYoutube.contains(video.getYoutubeVideoId())) {
                continue;
            }
            order++;
            out.add(new LearnLessonResponse(video, order));
            seenKeys.add(video.lessonKey());
            if (video.getYoutubeVideoId() != null) {
                seenYoutube.add(video.getYoutubeVideoId());
            }
        }
        return out;
    }

    private int displayOrderForCustom(LearnVideo video) {
        int base = LearnCatalog.allOrdered().size();
        return base + Math.max(1, video.getSortOrder());
    }

    private void applyRequest(LearnVideo video, LearnVideoRequest request) {
        String title = normalize(request.getTitle(), null);
        String description = normalize(request.getDescription(), null);
        String url = normalize(request.getUrl(), null);
        if (title == null || description == null || url == null) {
            throw new BusinessException("Title, description, and URL are required.");
        }
        if (!(url.startsWith("http://") || url.startsWith("https://"))) {
            throw new BusinessException("Video URL must start with http:// or https://");
        }
        String difficulty = normalize(request.getDifficulty(), "Beginner");
        if (!Set.of("Beginner", "Intermediate", "Advanced").contains(difficulty)) {
            throw new BusinessException("Difficulty must be Beginner, Intermediate, or Advanced.");
        }
        String youtubeId = YoutubeUrlParser.extractVideoId(url);
        video.setTitle(title);
        video.setDescription(description);
        video.setUrl(url);
        video.setCategory(normalize(request.getCategory(), "General"));
        video.setDifficulty(difficulty);
        video.setSectionKey(normalize(request.getSectionKey(), "custom"));
        video.setSectionTitle(normalize(request.getSectionTitle(), "6. My Added Videos"));
        video.setDurationLabel(blankToNull(request.getDurationLabel()));
        video.setYoutubeVideoId(youtubeId);
        video.setThumbnailVideoId(youtubeId);
    }

    private LearnProgressResponse buildProgress(Long userId) {
        List<LearnLessonResponse> all = buildMergedCatalog();
        List<LearnLessonProgress> rows = progressRepository.findByUserIdOrderByLastOpenedAtDesc(userId);
        Set<String> completed = new HashSet<>();
        Set<String> started = new HashSet<>();
        for (LearnLessonProgress row : rows) {
            started.add(row.getLessonKey());
            if (row.isCompleted()) {
                completed.add(row.getLessonKey());
            }
        }

        String continueKey = null;
        String continueTitle = null;
        for (LearnLessonProgress row : rows) {
            if (!row.isCompleted() && findLessonTitle(row.getLessonKey(), all).isPresent()) {
                continueKey = row.getLessonKey();
                continueTitle = findLessonTitle(row.getLessonKey(), all).orElse(null);
                break;
            }
        }
        if (continueKey == null) {
            for (LearnLessonResponse lesson : all) {
                if (!completed.contains(lesson.getKey())) {
                    continueKey = lesson.getKey();
                    continueTitle = lesson.getTitle();
                    break;
                }
            }
        }
        if (continueKey == null && !all.isEmpty()) {
            LearnLessonResponse last = all.get(all.size() - 1);
            continueKey = last.getKey();
            continueTitle = last.getTitle();
        }

        int total = all.size();
        int done = (int) all.stream().filter(l -> completed.contains(l.getKey())).count();
        int percent = total == 0 ? 0 : (int) Math.round(done * 100.0 / total);
        return new LearnProgressResponse(
                continueKey,
                continueTitle,
                done,
                total,
                percent,
                new ArrayList<>(completed),
                new ArrayList<>(started)
        );
    }

    private Optional<String> findLessonTitle(String key, List<LearnLessonResponse> all) {
        return all.stream().filter(l -> l.getKey().equals(key)).map(LearnLessonResponse::getTitle).findFirst();
    }

    private LearnEngagementResponse buildEngagement(String lessonKey, Long userId) {
        long likes = likeRepository.countByLessonKey(lessonKey);
        boolean liked = likeRepository.existsByLessonKeyAndUserId(lessonKey, userId);
        List<LearnCommentResponse> comments = commentRepository.findByLessonKeyOrderByCreatedAtAsc(lessonKey)
                .stream()
                .map(c -> new LearnCommentResponse(
                        c.getId(),
                        c.getBody(),
                        displayName(c.getUser()),
                        c.getUser().getId(),
                        c.getUser().getId().equals(userId),
                        c.getCreatedAt()
                ))
                .toList();
        return new LearnEngagementResponse(lessonKey, likes, liked, comments);
    }

    private void requireLessonKey(String lessonKey) {
        if (lessonKey == null || lessonKey.isBlank()) {
            throw new ResourceNotFoundException("Unknown lesson.");
        }
        if (LearnCatalog.findByKey(lessonKey).isPresent()) {
            return;
        }
        if (lessonKey.startsWith("CUSTOM_")) {
            try {
                long id = Long.parseLong(lessonKey.substring("CUSTOM_".length()));
                if (videoRepository.findById(id).isPresent()) {
                    return;
                }
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        if (lessonKey.startsWith("YT_")) {
            String youtubeId = lessonKey.substring("YT_".length());
            if (libraryRepository.findByYoutubeVideoId(youtubeId).isPresent()) {
                return;
            }
        }
        throw new ResourceNotFoundException("Unknown lesson: " + lessonKey);
    }

    private static String displayName(User user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }
        return user.getUsername();
    }

    private static String normalize(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
