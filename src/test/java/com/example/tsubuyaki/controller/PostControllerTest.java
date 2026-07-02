package com.example.tsubuyaki.controller;

import com.example.tsubuyaki.domain.Post;
import com.example.tsubuyaki.service.PostService;
import com.example.tsubuyaki.web.dto.PostForm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(PostController.class)
class PostControllerTest {

    private static final String POSTS_PATH = "/posts";
    private static final String POSTS_VIEW = "posts/list.html";
    private static final String POSTS_ATTRIBUTE = "posts";
    private static final String POST_FORM_PATH = "/posts/new";
    private static final String POST_FORM_VIEW = "posts/form.html";
    private static final String POST_FORM_ATTRIBUTE = "postForm";
    private static final String POST_DETAIL_VIEW = "posts/detail.html";
    private static final String POST_ATTRIBUTE = "post";
    private static final String QUERY_ATTRIBUTE = "q";
    private static final String USER_AGENT = "JUnitBrowser/1.0";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PostService postService;

    @Test
    @DisplayName("投稿一覧_最新投稿があるとき_最新50件を新着順のままビューに渡す")
    void 投稿一覧_最新投稿があるとき_最新50件を新着順のままビューに渡す() throws Exception {
        List<Post> posts = List.of(
                new Post("alice", "新しい投稿", Instant.parse("2026-05-23T10:00:00Z")),
                new Post("bob", "古い投稿", Instant.parse("2026-05-23T09:00:00Z"))
        );
        given(postService.findLatest50()).willReturn(posts);

        mockMvc.perform(get(POSTS_PATH))
                .andExpect(status().isOk())
                .andExpect(view().name(POSTS_VIEW))
                .andExpect(model().attribute(POSTS_ATTRIBUTE, posts));

        verify(postService).findLatest50();
    }

    @Test
    @DisplayName("投稿一覧_DB空のとき_空配列をビューに渡し空メッセージを表示する")
    void 投稿一覧_DB空のとき_空配列をビューに渡し空メッセージを表示する() throws Exception {
        List<Post> posts = List.of();
        given(postService.findLatest50()).willReturn(posts);

        mockMvc.perform(get(POSTS_PATH))
                .andExpect(status().isOk())
                .andExpect(view().name(POSTS_VIEW))
                .andExpect(model().attribute(POSTS_ATTRIBUTE, posts))
                .andExpect(content().string(containsString(">まだ投稿はありません<")));

        verify(postService).findLatest50();
    }

    @Test
    @DisplayName("投稿一覧_表示したとき_新規投稿フォームへのリンクを表示する")
    void 投稿一覧_表示したとき_新規投稿フォームへのリンクを表示する() throws Exception {
        given(postService.findLatest50()).willReturn(List.of());

        mockMvc.perform(get(POSTS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/posts/new\"")))
                .andExpect(content().string(containsString(">新規投稿<")));

        verify(postService).findLatest50();
    }

    @Test
    @DisplayName("投稿一覧_表示したとき_GET_postsへ送信する更新ボタンを表示する")
    void 投稿一覧_表示したとき_GET_postsへ送信する更新ボタンを表示する() throws Exception {
        given(postService.findLatest50()).willReturn(List.of());

        mockMvc.perform(get(POSTS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<form action=\"/posts/\" method=\"get\"")))
                .andExpect(content().string(containsString("<button type=\"submit\">更新</button>")));

        verify(postService).findLatest50();
    }

    @Test
    @DisplayName("投稿一覧_51件以上あるとき_一覧画面に新着50件だけ表示する")
    void 投稿一覧_51件以上あるとき_一覧画面に新着50件だけ表示する() throws Exception {
        Instant base = Instant.parse("2026-05-23T10:00:00Z");
        List<Post> posts = java.util.stream.IntStream.rangeClosed(1, 50)
                .mapToObj(i -> new Post("user" + i, "新着投稿" + i, base.minusSeconds(i)))
                .toList();
        given(postService.findLatest50()).willReturn(posts);

        mockMvc.perform(get(POSTS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("新着投稿1")))
                .andExpect(content().string(containsString("新着投稿50")))
                .andExpect(content().string(not(containsString("新着投稿51"))));

        verify(postService).findLatest50();
    }

    @Test
    @DisplayName("投稿検索_q指定あり_本文にキーワードを含む投稿だけをビューに渡す")
    void 投稿検索_q指定あり_本文にキーワードを含む投稿だけをビューに渡す() throws Exception {
        List<Post> posts = List.of(
                new Post("alice", "Javaの共有です", Instant.parse("2026-05-23T10:00:00Z"))
        );
        given(postService.findLatest50("Java")).willReturn(posts);

        mockMvc.perform(get(POSTS_PATH).param("q", "Java"))
                .andExpect(status().isOk())
                .andExpect(view().name(POSTS_VIEW))
                .andExpect(model().attribute(POSTS_ATTRIBUTE, posts))
                .andExpect(model().attribute(QUERY_ATTRIBUTE, "Java"))
                .andExpect(content().string(containsString("Javaの共有です")))
                .andExpect(content().string(not(containsString("含まない投稿"))));

        verify(postService).findLatest50("Java");
    }

    @Test
    @DisplayName("投稿検索_一致する投稿がないとき_空配列をビューに渡し空メッセージを表示する")
    void 投稿検索_一致する投稿がないとき_空配列をビューに渡し空メッセージを表示する() throws Exception {
        given(postService.findLatest50("not-found")).willReturn(List.of());

        mockMvc.perform(get(POSTS_PATH).param("q", "not-found"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(POSTS_ATTRIBUTE, List.of()))
                .andExpect(content().string(containsString(">まだ投稿はありません<")));

        verify(postService).findLatest50("not-found");
    }

    @Test
    @DisplayName("投稿一覧_表示したとき_GET_postsへ送信する検索フォームを表示する")
    void 投稿一覧_表示したとき_GET_postsへ送信する検索フォームを表示する() throws Exception {
        given(postService.findLatest50()).willReturn(List.of());

        mockMvc.perform(get(POSTS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<form action=\"/posts\" method=\"get\"")))
                .andExpect(content().string(containsString("type=\"text\"")))
                .andExpect(content().string(containsString("name=\"q\"")))
                .andExpect(content().string(containsString("<button type=\"submit\">検索</button>")));

        verify(postService).findLatest50();
    }

    @Test
    @DisplayName("投稿一覧_表示したとき_写真SNS風のレイアウトクラスを表示する")
    void 投稿一覧_表示したとき_写真Sns風のレイアウトクラスを表示する() throws Exception {
        given(postService.findLatest50()).willReturn(List.of());

        mockMvc.perform(get(POSTS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"topbar\"")))
                .andExpect(content().string(containsString("class=\"brand\"")))
                .andExpect(content().string(containsString("class=\"feed\"")))
                .andExpect(content().string(containsString("class=\"post-card\"")));

        verify(postService).findLatest50();
    }

    @Test
    @DisplayName("投稿一覧_投稿があるとき_投稿者内容投稿日の順でレンダリングする")
    void 投稿一覧_投稿があるとき_投稿者内容投稿日の順でレンダリングする() throws Exception {
        Post post = new Post("alice", "順序を確認する本文", Instant.parse("2026-05-23T10:00:00Z"));
        given(postService.findLatest50()).willReturn(List.of(post));

        mockMvc.perform(get(POSTS_PATH))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String html = result.getResponse().getContentAsString();
                    int authorIndex = html.indexOf("class=\"post__author\"");
                    int bodyIndex = html.indexOf("class=\"post__body\"");
                    int createdAtIndex = html.indexOf("class=\"post__created-at\"");
                    org.assertj.core.api.Assertions.assertThat(authorIndex).isNotNegative();
                    org.assertj.core.api.Assertions.assertThat(bodyIndex).isGreaterThan(authorIndex);
                    org.assertj.core.api.Assertions.assertThat(createdAtIndex).isGreaterThan(bodyIndex);
                });

        verify(postService).findLatest50();
    }

    @Test
    @DisplayName("新規投稿フォーム_GETリクエスト_空のPostFormをビューに渡す")
    void 新規投稿フォーム_GETリクエスト_空のPostFormをビューに渡す() throws Exception {
        mockMvc.perform(get(POST_FORM_PATH))
                .andExpect(status().isOk())
                .andExpect(view().name(POST_FORM_VIEW))
                .andExpect(model().attribute(POST_FORM_ATTRIBUTE, instanceOf(PostForm.class)));
    }

    @Test
    @DisplayName("新規投稿フォーム_GETリクエスト_アバター色の選択項目を表示する")
    void 新規投稿フォーム_GETリクエスト_アバター色の選択項目を表示する() throws Exception {
        mockMvc.perform(get(POST_FORM_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"avatarColor\"")))
                .andExpect(content().string(containsString("type=\"radio\"")))
                .andExpect(content().string(containsString("value=\"red\"")))
                .andExpect(content().string(containsString("value=\"blue\"")))
                .andExpect(content().string(containsString("value=\"green\"")));
    }

    @Test
    @DisplayName("投稿作成_入力値が妥当なとき_保存して投稿一覧へリダイレクトする")
    void 投稿作成_入力値が妥当なとき_保存して投稿一覧へリダイレクトする() throws Exception {
        mockMvc.perform(post(POSTS_PATH)
                        .param("author", "alice")
                        .param("body", "今日の共有です")
                        .param("avatarColor", "blue"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(POSTS_PATH));

        verify(postService).create("alice", "今日の共有です", "blue");
        verifyNoMoreInteractions(postService);
    }

    @Test
    @DisplayName("投稿作成_投稿者名が未送信のとき_フォームを再表示し必須エラーを表示する")
    void 投稿作成_投稿者名が未送信のとき_フォームを再表示し必須エラーを表示する() throws Exception {
        mockMvc.perform(post(POSTS_PATH)
                        .param("body", "本文はあります")
                        .param("avatarColor", "red"))
                .andExpect(status().isOk())
                .andExpect(view().name(POST_FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(POST_FORM_ATTRIBUTE, "author"))
                .andExpect(content().string(containsString("投稿者名を入力してください")));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("投稿作成_投稿者と本文が空白のみのとき_フォームを再表示しエラーを表示する")
    void 投稿作成_投稿者と本文が空白のみのとき_フォームを再表示しエラーを表示する() throws Exception {
        mockMvc.perform(post(POSTS_PATH)
                        .param("author", "   ")
                        .param("body", "   ")
                        .param("avatarColor", "green"))
                .andExpect(status().isOk())
                .andExpect(view().name(POST_FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(POST_FORM_ATTRIBUTE, "author", "body"))
                .andExpect(content().string(containsString("投稿者名を入力してください")))
                .andExpect(content().string(containsString("本文を入力してください")));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("投稿作成_本文が文字数超過のとき_選択したアバター色を保持してフォームを再表示する")
    void 投稿作成_本文が文字数超過のとき_選択したアバター色を保持してフォームを再表示する() throws Exception {
        String tooLongBody = "あ".repeat(281);

        mockMvc.perform(post(POSTS_PATH)
                        .param("author", "alice")
                        .param("body", tooLongBody)
                        .param("avatarColor", "green"))
                .andExpect(status().isOk())
                .andExpect(view().name(POST_FORM_VIEW))
                .andExpect(model().attributeHasFieldErrors(POST_FORM_ATTRIBUTE, "body"))
                .andExpect(model().attribute(POST_FORM_ATTRIBUTE,
                        org.hamcrest.Matchers.hasProperty("avatarColor", org.hamcrest.Matchers.equalTo("green"))))
                .andExpect(content().string(containsString("value=\"green\"")))
                .andExpect(content().string(containsString("checked=\"checked\"")));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("投稿詳細_存在するIDのとき_投稿をビューに渡す")
    void 投稿詳細_存在するIdのとき_投稿をビューに渡す() throws Exception {
        Post post = new Post("alice", "詳細で表示する投稿", Instant.parse("2026-05-23T10:00:00Z"));
        given(postService.findById(1L)).willReturn(Optional.of(post));

        mockMvc.perform(get(POSTS_PATH + "/1"))
                .andExpect(status().isOk())
                .andExpect(view().name(POST_DETAIL_VIEW))
                .andExpect(model().attribute(POST_ATTRIBUTE, post))
                .andExpect(content().string(containsString("alice")))
                .andExpect(content().string(containsString("詳細で表示する投稿")))
                .andExpect(content().string(containsString("いいね数")))
                .andExpect(content().string(containsString("action=\"/posts/1/likes\"")))
                .andExpect(content().string(containsString("<button type=\"submit\">Like</button>")))
                .andExpect(content().string(containsString("action=\"/posts/1/delete\"")))
                .andExpect(content().string(containsString("<button type=\"submit\">削除</button>")));

        verify(postService).findById(1L);
        verify(postService).countLikes(1L);
    }

    @Test
    @DisplayName("投稿詳細_存在しないIDのとき_404を返す")
    void 投稿詳細_存在しないIdのとき_404を返す() throws Exception {
        given(postService.findById(999L)).willReturn(Optional.empty());

        mockMvc.perform(get(POSTS_PATH + "/999"))
                .andExpect(status().isNotFound());

        verify(postService).findById(999L);
    }

    @Test
    @DisplayName("いいね_POSTリクエスト_IPとUserAgentからclientHashを生成してトグルする")
    void いいね_POSTリクエスト_IPとUserAgentからclientHashを生成してトグルする() throws Exception {
        mockMvc.perform(post(POSTS_PATH + "/1/likes")
                        .with(request -> {
                            request.setRemoteAddr("192.0.2.10");
                            return request;
                        })
                        .header("User-Agent", USER_AGENT))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(POSTS_PATH + "/1"));

        verify(postService).toggleLike(1L, "8d74f03a");
    }

    @Test
    @DisplayName("投稿削除_POSTリクエスト_論理削除して一覧へリダイレクトする")
    void 投稿削除_POSTリクエスト_論理削除して一覧へリダイレクトする() throws Exception {
        mockMvc.perform(post(POSTS_PATH + "/1/delete"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(POSTS_PATH));

        verify(postService).delete(1L);
    }
}
