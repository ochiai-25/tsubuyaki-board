-- =========================================================================
-- 社内つぶやきボード V4: POSTS に論理削除日時を追加
-- deleted_at が NULL の投稿だけを一覧・検索対象にする。
-- =========================================================================

ALTER TABLE posts ADD deleted_at TIMESTAMP(6);

CREATE INDEX posts_deleted_created_at_idx ON posts (deleted_at, created_at);
