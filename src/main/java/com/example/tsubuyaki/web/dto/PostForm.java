package com.example.tsubuyaki.web.dto;

import com.example.tsubuyaki.domain.Post;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class PostForm {

    private static final String AVATAR_COLOR_PATTERN = "red|blue|green";

    @NotBlank(message = "投稿者名を入力してください")
    @Size(min = 1, max = 30, message = "投稿者名は 1 文字以上 30 文字以内で入力してください")
    private String author;

    @NotBlank(message = "本文を入力してください")
    @Size(min = 1, max = 280, message = "本文は 1 文字以上 280 文字以内で入力してください")
    private String body;

    @NotBlank(message = "アバター色を選択してください")
    @Pattern(regexp = AVATAR_COLOR_PATTERN, message = "アバター色は red, blue, green から選択してください")
    private String avatarColor = Post.DEFAULT_AVATAR_COLOR;

    public PostForm() {
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getAvatarColor() {
        return avatarColor;
    }

    public void setAvatarColor(String avatarColor) {
        this.avatarColor = avatarColor;
    }
}
