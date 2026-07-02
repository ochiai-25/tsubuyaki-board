package com.example.tsubuyaki.service;

import com.example.tsubuyaki.domain.Post;
import com.example.tsubuyaki.domain.PostLike;
import com.example.tsubuyaki.repository.PostLikeRepository;
import com.example.tsubuyaki.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository repository;
    private final PostLikeRepository likeRepository;

    public PostService(PostRepository repository, PostLikeRepository likeRepository) {
        this.repository = repository;
        this.likeRepository = likeRepository;
    }

    public List<Post> findLatest50() {
        return repository.findTop50ByDeletedAtIsNullOrderByCreatedAtDesc();
    }

    public List<Post> findLatest50(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return findLatest50();
        }
        return repository.findTop50ByBodyContainingAndDeletedAtIsNullOrderByCreatedAtDesc(keyword);
    }

    public Optional<Post> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional
    public Post create(String author, String body, String avatarColor) {
        return repository.save(new Post(author, body, avatarColor, Instant.now()));
    }

    @Transactional
    public void delete(Long id) {
        Post post = repository.findById(id).orElseThrow();
        post.markDeleted(Instant.now());
    }

    @Transactional
    public long toggleLike(Long postId, String clientHash) {
        Optional<PostLike> existing = likeRepository.findByPostIdAndClientHash(postId, clientHash);
        if (existing.isPresent()) {
            likeRepository.delete(existing.get());
            return likeRepository.countByPostId(postId);
        }

        Post post = repository.findById(postId).orElseThrow();
        likeRepository.save(new PostLike(post, clientHash));
        return likeRepository.countByPostId(postId);
    }

    public long countLikes(Long postId) {
        return likeRepository.countByPostId(postId);
    }
}
