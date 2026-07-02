package com.example.tsubuyaki.service;

import com.example.tsubuyaki.domain.Post;
import com.example.tsubuyaki.domain.PostLike;
import com.example.tsubuyaki.repository.PostLikeRepository;
import com.example.tsubuyaki.repository.PostRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private PostLikeRepository postLikeRepository;

    @InjectMocks
    private PostService postService;

    @Test
    @DisplayName("Service_投稿一覧取得_Repositoryの最新50件取得を委譲する")
    void Service_投稿一覧取得_Repositoryの最新50件取得を委譲する() {
        List<Post> posts = List.of(
                new Post("alice", "新しい投稿", Instant.parse("2026-05-23T10:00:00Z")),
                new Post("bob", "古い投稿", Instant.parse("2026-05-23T09:00:00Z"))
        );
        given(postRepository.findTop50ByDeletedAtIsNullOrderByCreatedAtDesc()).willReturn(posts);

        List<Post> actual = postService.findLatest50();

        assertThat(actual).isSameAs(posts);
        verify(postRepository).findTop50ByDeletedAtIsNullOrderByCreatedAtDesc();
    }

    @Test
    @DisplayName("Service_投稿検索_キーワードありなら本文部分一致の最新50件取得を委譲する")
    void Service_投稿検索_キーワードありなら本文部分一致の最新50件取得を委譲する() {
        List<Post> posts = List.of(
                new Post("alice", "Javaの共有です", Instant.parse("2026-05-23T10:00:00Z"))
        );
        given(postRepository.findTop50ByBodyContainingAndDeletedAtIsNullOrderByCreatedAtDesc("Java"))
                .willReturn(posts);

        List<Post> actual = postService.findLatest50("Java");

        assertThat(actual).isSameAs(posts);
        verify(postRepository).findTop50ByBodyContainingAndDeletedAtIsNullOrderByCreatedAtDesc("Java");
    }

    @Test
    @DisplayName("Service_投稿検索_空文字なら従来の最新50件取得を委譲する")
    void Service_投稿検索_空文字なら従来の最新50件取得を委譲する() {
        List<Post> posts = List.of(
                new Post("alice", "最新投稿", Instant.parse("2026-05-23T10:00:00Z"))
        );
        given(postRepository.findTop50ByDeletedAtIsNullOrderByCreatedAtDesc()).willReturn(posts);

        List<Post> actual = postService.findLatest50(" ");

        assertThat(actual).isSameAs(posts);
        verify(postRepository).findTop50ByDeletedAtIsNullOrderByCreatedAtDesc();
    }

    @Test
    @DisplayName("Service_投稿作成_投稿者と本文とアバター色と作成日時を保存する")
    void Service_投稿作成_投稿者と本文とアバター色と作成日時を保存する() {
        Instant before = Instant.now();

        postService.create("alice", "今日の共有です", "green");

        ArgumentCaptor<Post> captor = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).save(captor.capture());
        Post saved = captor.getValue();
        assertThat(saved.getAuthor()).isEqualTo("alice");
        assertThat(saved.getBody()).isEqualTo("今日の共有です");
        assertThat(saved.getAvatarColor()).isEqualTo("green");
        assertThat(saved.getCreatedAt()).isBetween(before, Instant.now());
    }

    @Test
    @DisplayName("Service_投稿削除_削除日時を設定し物理削除しない")
    void Service_投稿削除_削除日時を設定し物理削除しない() {
        Post post = new Post("alice", "削除対象", Instant.parse("2026-05-23T10:00:00Z"));
        given(postRepository.findById(1L)).willReturn(Optional.of(post));
        Instant before = Instant.now();

        postService.delete(1L);

        assertThat(post.getDeletedAt()).isBetween(before, Instant.now());
        verify(postRepository).findById(1L);
        verify(postRepository, never()).delete(post);
        verify(postRepository, never()).deleteById(1L);
    }

    @Test
    @DisplayName("Service_投稿詳細取得_ID検索をRepositoryに委譲する")
    void Service_投稿詳細取得_ID検索をRepositoryに委譲する() {
        Post post = new Post("alice", "詳細", Instant.parse("2026-05-23T10:00:00Z"));
        given(postRepository.findById(1L)).willReturn(Optional.of(post));

        Optional<Post> actual = postService.findById(1L);

        assertThat(actual).contains(post);
        verify(postRepository).findById(1L);
    }

    @Test
    @DisplayName("Service_いいねトグル_未いいねなら追加して件数を1増やす")
    void Service_いいねトグル_未いいねなら追加して件数を1増やす() {
        Post post = new Post("alice", "詳細", Instant.parse("2026-05-23T10:00:00Z"));
        given(postRepository.findById(1L)).willReturn(Optional.of(post));
        given(postLikeRepository.findByPostIdAndClientHash(1L, "4e272572")).willReturn(Optional.empty());
        given(postLikeRepository.countByPostId(1L)).willReturn(1L);

        long actual = postService.toggleLike(1L, "4e272572");

        assertThat(actual).isEqualTo(1L);
        ArgumentCaptor<PostLike> captor = ArgumentCaptor.forClass(PostLike.class);
        verify(postLikeRepository).save(captor.capture());
        assertThat(captor.getValue().getPost()).isSameAs(post);
        assertThat(captor.getValue().getClientHash()).isEqualTo("4e272572");
        verify(postLikeRepository, never()).delete(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Service_いいねトグル_同一clientHashがいいね済みなら削除して件数を減らす")
    void Service_いいねトグル_同一clientHashがいいね済みなら削除して件数を減らす() {
        Post post = new Post("alice", "詳細", Instant.parse("2026-05-23T10:00:00Z"));
        PostLike like = new PostLike(post, "4e272572");
        given(postLikeRepository.findByPostIdAndClientHash(1L, "4e272572")).willReturn(Optional.of(like));
        given(postLikeRepository.countByPostId(1L)).willReturn(0L);

        long actual = postService.toggleLike(1L, "4e272572");

        assertThat(actual).isEqualTo(0L);
        verify(postLikeRepository).delete(like);
        verify(postLikeRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Service_いいね数取得_Repositoryの件数取得に委譲する")
    void Service_いいね数取得_Repositoryの件数取得に委譲する() {
        given(postLikeRepository.countByPostId(1L)).willReturn(3L);

        long actual = postService.countLikes(1L);

        assertThat(actual).isEqualTo(3L);
        verify(postLikeRepository).countByPostId(1L);
    }
}
