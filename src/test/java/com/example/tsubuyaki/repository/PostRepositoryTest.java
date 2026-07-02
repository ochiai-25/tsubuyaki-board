package com.example.tsubuyaki.repository;

import com.example.tsubuyaki.domain.Post;
import com.example.tsubuyaki.domain.PostLike;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("h2")
class PostRepositoryTest {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private PostLikeRepository postLikeRepository;

    @Test
    @DisplayName("Repository_最新50件取得_新着順で50件だけ返す")
    void Repository_最新50件取得_新着順で50件だけ返す() {
        Instant base = Instant.parse("2026-05-23T10:00:00Z");
        List<Post> posts = new ArrayList<>();
        for (int i = 0; i < 51; i++) {
            posts.add(new Post("user" + i, "投稿" + i, base.plusSeconds(i)));
        }
        postRepository.saveAll(posts);

        List<Post> actual = postRepository.findTop50ByDeletedAtIsNullOrderByCreatedAtDesc();

        assertThat(actual).hasSize(50);
        assertThat(actual.get(0).getBody()).isEqualTo("投稿50");
        assertThat(actual.get(49).getBody()).isEqualTo("投稿1");
        assertThat(actual)
                .extracting(Post::getCreatedAt)
                .isSortedAccordingTo((left, right) -> right.compareTo(left));
    }

    @Test
    @DisplayName("Repository_本文部分一致検索_キーワードを含む投稿だけ返す")
    void Repository_本文部分一致検索_キーワードを含む投稿だけ返す() {
        postRepository.save(new Post("alice", "Javaの共有です", Instant.parse("2026-05-23T10:00:00Z")));
        postRepository.save(new Post("bob", "DBの共有です", Instant.parse("2026-05-23T11:00:00Z")));

        List<Post> actual = postRepository.findTop50ByBodyContainingAndDeletedAtIsNullOrderByCreatedAtDesc("Java");

        assertThat(actual)
                .extracting(Post::getBody)
                .containsExactly("Javaの共有です");
    }

    @Test
    @DisplayName("Repository_投稿保存_アバター色を保存して取得できる")
    void Repository_投稿保存_アバター色を保存して取得できる() {
        Post saved = postRepository.save(new Post(
                "alice",
                "色付き投稿です",
                "blue",
                Instant.parse("2026-05-23T10:00:00Z")
        ));

        Post actual = postRepository.findById(saved.getId()).orElseThrow();

        assertThat(actual.getAvatarColor()).isEqualTo("blue");
    }

    @Test
    @DisplayName("Repository_本文部分一致検索_大文字小文字を区別する")
    void Repository_本文部分一致検索_大文字小文字を区別する() {
        postRepository.save(new Post("alice", "Javaの共有です", Instant.parse("2026-05-23T10:00:00Z")));
        postRepository.save(new Post("bob", "javaの共有です", Instant.parse("2026-05-23T11:00:00Z")));

        List<Post> actual = postRepository.findTop50ByBodyContainingAndDeletedAtIsNullOrderByCreatedAtDesc("Java");

        assertThat(actual)
                .extracting(Post::getBody)
                .containsExactly("Javaの共有です");
    }

    @Test
    @DisplayName("Repository_本文部分一致検索_新着順で50件だけ返す")
    void Repository_本文部分一致検索_新着順で50件だけ返す() {
        Instant base = Instant.parse("2026-05-23T10:00:00Z");
        List<Post> posts = new ArrayList<>();
        for (int i = 0; i < 51; i++) {
            posts.add(new Post("user" + i, "Java投稿" + i, base.plusSeconds(i)));
        }
        posts.add(new Post("other", "DB投稿", base.plusSeconds(100)));
        postRepository.saveAll(posts);

        List<Post> actual = postRepository.findTop50ByBodyContainingAndDeletedAtIsNullOrderByCreatedAtDesc("Java");

        assertThat(actual).hasSize(50);
        assertThat(actual.get(0).getBody()).isEqualTo("Java投稿50");
        assertThat(actual.get(49).getBody()).isEqualTo("Java投稿1");
        assertThat(actual)
                .extracting(Post::getCreatedAt)
                .isSortedAccordingTo((left, right) -> right.compareTo(left));
        assertThat(actual)
                .extracting(Post::getBody)
                .doesNotContain("DB投稿", "Java投稿0");
    }

    @Test
    @DisplayName("Repository_最新50件取得_論理削除済み投稿を返さない")
    void Repository_最新50件取得_論理削除済み投稿を返さない() {
        postRepository.save(new Post("alice", "表示する投稿", Instant.parse("2026-05-23T10:00:00Z")));
        Post deleted = new Post("bob", "削除済み投稿", Instant.parse("2026-05-23T11:00:00Z"));
        deleted.markDeleted(Instant.parse("2026-05-23T12:00:00Z"));
        postRepository.save(deleted);

        List<Post> actual = postRepository.findTop50ByDeletedAtIsNullOrderByCreatedAtDesc();

        assertThat(actual)
                .extracting(Post::getBody)
                .contains("表示する投稿")
                .doesNotContain("削除済み投稿");
    }

    @Test
    @DisplayName("Repository_本文部分一致検索_論理削除済み投稿を返さない")
    void Repository_本文部分一致検索_論理削除済み投稿を返さない() {
        postRepository.save(new Post("alice", "Java 表示する投稿", Instant.parse("2026-05-23T10:00:00Z")));
        Post deleted = new Post("bob", "Java 削除済み投稿", Instant.parse("2026-05-23T11:00:00Z"));
        deleted.markDeleted(Instant.parse("2026-05-23T12:00:00Z"));
        postRepository.save(deleted);

        List<Post> actual = postRepository
                .findTop50ByBodyContainingAndDeletedAtIsNullOrderByCreatedAtDesc("Java");

        assertThat(actual)
                .extracting(Post::getBody)
                .containsExactly("Java 表示する投稿");
    }

    @Test
    @DisplayName("Repository_いいね検索と件数取得_postIdとclientHashで検索し投稿別件数を返す")
    void Repository_いいね検索と件数取得_postIdとclientHashで検索し投稿別件数を返す() {
        Post post = postRepository.save(new Post(
                "alice",
                "いいね対象",
                Instant.parse("2026-05-23T10:00:00Z")
        ));
        postLikeRepository.save(new PostLike(post, "4e272572"));

        assertThat(postLikeRepository.findByPostIdAndClientHash(post.getId(), "4e272572"))
                .isPresent()
                .get()
                .extracting(PostLike::getClientHash)
                .isEqualTo("4e272572");
        assertThat(postLikeRepository.countByPostId(post.getId())).isEqualTo(1L);
    }
}
