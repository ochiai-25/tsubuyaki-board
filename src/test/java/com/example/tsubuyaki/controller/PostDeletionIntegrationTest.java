package com.example.tsubuyaki.controller;

import com.example.tsubuyaki.domain.Post;
import com.example.tsubuyaki.repository.PostRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class PostDeletionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PostRepository postRepository;

    @Test
    @DisplayName("投稿削除_POSTリクエスト_deletedAtを設定しレコードを残して一覧へリダイレクトする")
    void 投稿削除_POSTリクエスト_deletedAtを設定しレコードを残して一覧へリダイレクトする() throws Exception {
        Post post = postRepository.save(new Post(
                "alice",
                "論理削除対象",
                Instant.parse("2026-05-23T10:00:00Z")
        ));
        Instant before = Instant.now();

        mockMvc.perform(post("/posts/" + post.getId() + "/delete"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/posts"));

        assertThat(postRepository.findById(post.getId()))
                .isPresent()
                .get()
                .satisfies(actual -> assertThat(actual.getDeletedAt()).isBetween(before, Instant.now()));
    }

    @Test
    @DisplayName("投稿一覧_GETリクエスト_論理削除済み投稿をModelに含めない")
    void 投稿一覧_GETリクエスト_論理削除済み投稿をModelに含めない() throws Exception {
        postRepository.save(new Post(
                "alice",
                "C2一覧に表示する投稿",
                Instant.parse("2026-05-23T10:00:00Z")
        ));
        Post deleted = new Post(
                "bob",
                "C2一覧に表示しない投稿",
                Instant.parse("2026-05-23T11:00:00Z")
        );
        deleted.markDeleted(Instant.parse("2026-05-23T12:00:00Z"));
        postRepository.save(deleted);

        List<Post> posts = postsModel(mockMvc.perform(get("/posts"))
                .andExpect(status().isOk())
                .andReturn()
                .getModelAndView()
                .getModel()
                .get("posts"));

        assertThat(posts)
                .extracting(Post::getBody)
                .contains("C2一覧に表示する投稿")
                .doesNotContain("C2一覧に表示しない投稿");
    }

    @Test
    @DisplayName("投稿検索_GETリクエスト_論理削除済み投稿をModelに含めない")
    void 投稿検索_GETリクエスト_論理削除済み投稿をModelに含めない() throws Exception {
        postRepository.save(new Post(
                "alice",
                "C2SearchKeyword 表示する投稿",
                Instant.parse("2026-05-23T10:00:00Z")
        ));
        Post deleted = new Post(
                "bob",
                "C2SearchKeyword 表示しない投稿",
                Instant.parse("2026-05-23T11:00:00Z")
        );
        deleted.markDeleted(Instant.parse("2026-05-23T12:00:00Z"));
        postRepository.save(deleted);

        List<Post> posts = postsModel(mockMvc.perform(get("/posts").param("q", "C2SearchKeyword"))
                .andExpect(status().isOk())
                .andReturn()
                .getModelAndView()
                .getModel()
                .get("posts"));

        assertThat(posts)
                .extracting(Post::getBody)
                .containsExactly("C2SearchKeyword 表示する投稿");
    }

    @SuppressWarnings("unchecked")
    private List<Post> postsModel(Object posts) {
        return (List<Post>) posts;
    }
}
