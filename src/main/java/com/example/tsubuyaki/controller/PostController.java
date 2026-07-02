package com.example.tsubuyaki.controller;

import com.example.tsubuyaki.domain.Post;
import com.example.tsubuyaki.service.PostService;
import com.example.tsubuyaki.web.dto.PostForm;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@Controller
public class PostController {

    private static final int CLIENT_HASH_LENGTH = 8;
    private static final String POSTS_ATTRIBUTE = "posts";
    private static final String POSTS_LIST_VIEW = "posts/list.html";
    private static final String QUERY_ATTRIBUTE = "q";
    private static final String POST_ATTRIBUTE = "post";
    private static final String POST_ID_ATTRIBUTE = "postId";
    private static final String LIKE_COUNT_ATTRIBUTE = "likeCount";
    private static final String POST_FORM_ATTRIBUTE = "postForm";
    private static final String POST_FORM_VIEW = "posts/form.html";
    private static final String POST_DETAIL_VIEW = "posts/detail.html";
    private static final String SHA_256 = "SHA-256";
    private static final String USER_AGENT_HEADER = "User-Agent";

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping({ "/", "/posts", "/posts/" })
    public String list(@RequestParam(name = "q", required = false) String keyword, Model model) {
        model.addAttribute(QUERY_ATTRIBUTE, keyword == null ? "" : keyword);
        model.addAttribute(POSTS_ATTRIBUTE, findPosts(keyword));
        return POSTS_LIST_VIEW;
    }

    private List<Post> findPosts(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return postService.findLatest50();
        }
        return postService.findLatest50(keyword);
    }

    @GetMapping("/posts/new")
    public String newForm(Model model) {
        model.addAttribute(POST_FORM_ATTRIBUTE, new PostForm());
        return POST_FORM_VIEW;
    }

    @GetMapping("/posts/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute(POST_ATTRIBUTE, postService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        model.addAttribute(POST_ID_ATTRIBUTE, id);
        model.addAttribute(LIKE_COUNT_ATTRIBUTE, postService.countLikes(id));
        return POST_DETAIL_VIEW;
    }

    @PostMapping("/posts")
    public String create(@Valid PostForm postForm, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return POST_FORM_VIEW;
        }

        postService.create(postForm.getAuthor(), postForm.getBody(), postForm.getAvatarColor());
        return "redirect:/posts";
    }

    @PostMapping("/posts/{id}/likes")
    public String toggleLike(@PathVariable Long id, HttpServletRequest request) {
        postService.toggleLike(id, clientHash(request));
        return "redirect:/posts/" + id;
    }

    @PostMapping("/posts/{id}/delete")
    public String delete(@PathVariable Long id) {
        postService.delete(id);
        return "redirect:/posts";
    }

    private String clientHash(HttpServletRequest request) {
        String userAgent = request.getHeader(USER_AGENT_HEADER);
        if (userAgent == null) {
            userAgent = "";
        }
        String source = request.getRemoteAddr() + userAgent;
        byte[] digest = sha256(source);
        return HexFormat.of().formatHex(digest).substring(0, CLIENT_HASH_LENGTH);
    }

    private byte[] sha256(String source) {
        try {
            return MessageDigest.getInstance(SHA_256).digest(source.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is not available", e);
        }
    }
}
