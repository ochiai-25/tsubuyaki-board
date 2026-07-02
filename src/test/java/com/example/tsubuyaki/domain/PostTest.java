package com.example.tsubuyaki.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PostTest {

    @Test
    @DisplayName("createdAt_OracleのTIMESTAMP列_タイムゾーンなしTIMESTAMPとして扱う")
    void createdAt_OracleのTIMESTAMP列_タイムゾーンなしTIMESTAMPとして扱う() throws Exception {
        JdbcTypeCode jdbcTypeCode = Post.class.getDeclaredField("createdAt")
                .getAnnotation(JdbcTypeCode.class);

        assertThat(jdbcTypeCode).isNotNull();
        assertThat(jdbcTypeCode.value()).isEqualTo(SqlTypes.TIMESTAMP);
    }
}
