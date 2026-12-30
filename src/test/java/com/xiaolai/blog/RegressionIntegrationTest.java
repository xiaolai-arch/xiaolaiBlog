package com.xiaolai.blog;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaolai.blog.service.ArticleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DATABASE_URL:jdbc:h2:mem:regression;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,VALUE}",
        "spring.datasource.driver-class-name=${TEST_DATABASE_DRIVER:org.h2.Driver}",
        "spring.datasource.username=${TEST_DATABASE_USERNAME:sa}", "spring.datasource.password=${TEST_DATABASE_PASSWORD:}",
        "jwt.secret=test-only-jwt-secret-that-is-long-enough-for-hs256",
        "mybatis-plus.configuration.log-impl=org.apache.ibatis.logging.nologging.NoLoggingImpl"
})
@AutoConfigureMockMvc
class RegressionIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder passwords;
    @Autowired ObjectMapper json;
    @Autowired ArticleService articles;

    @BeforeEach
    void schema() throws Exception {
        try (var connection = db.getDataSource().getConnection()) {
            if ("MySQL".equals(connection.getMetaData().getDatabaseProductName())) {
                // Only the disposable databases created by tools/verify_mysql.sh may be cleared.
                assertTrue(connection.getCatalog().matches("xiaolai_test_[a-z0-9_]+"), "A disposable test database is required");
                for (String table : new String[]{"content_revision", "article_tag", "comment", "article", "category", "tag", "media", "user"}) {
                    db.execute("DELETE FROM `" + table + "`");
                }
                createAdmin();
                return;
            }
        }
        db.execute("DROP ALL OBJECTS");
        db.execute("CREATE TABLE user (id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(30) UNIQUE, password VARCHAR(255), " +
                "nickname VARCHAR(50), email VARCHAR(100), avatar VARCHAR(255), bio VARCHAR(500), role VARCHAR(20) DEFAULT 'user', " +
                "token_version BIGINT DEFAULT 0 NOT NULL, login_attempts INT DEFAULT 0, lock_time TIMESTAMP, create_time TIMESTAMP, update_time TIMESTAMP)");
        db.execute("CREATE TABLE article(id BIGINT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(100), slug VARCHAR(100), summary VARCHAR(100), " +
                "content_md CLOB, content_html CLOB, cover_url VARCHAR(255), category_id BIGINT, status INT, is_top INT, views INT, " +
                "publish_at TIMESTAMP, series_name VARCHAR(100) DEFAULT '', series_order INT DEFAULT 0, password VARCHAR(255), seo_title VARCHAR(100), seo_description VARCHAR(100), create_time TIMESTAMP, update_time TIMESTAMP, deleted INT DEFAULT 0)");
        db.execute("CREATE TABLE category(id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100), slug VARCHAR(100), description VARCHAR(200), create_time TIMESTAMP, update_time TIMESTAMP)");
        db.execute("CREATE TABLE tag(id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100), slug VARCHAR(100), create_time TIMESTAMP, update_time TIMESTAMP)");
        db.execute("CREATE TABLE article_tag(id BIGINT PRIMARY KEY, article_id BIGINT, tag_id BIGINT)");
        db.execute("CREATE TABLE comment(id BIGINT AUTO_INCREMENT PRIMARY KEY, article_id BIGINT, parent_id BIGINT, nickname VARCHAR(100), " +
                "email VARCHAR(100), website VARCHAR(200), content_md CLOB, content_html CLOB, status INT, is_admin INT, " +
                "create_time TIMESTAMP, update_time TIMESTAMP)");
        db.execute("CREATE TABLE media(id BIGINT AUTO_INCREMENT PRIMARY KEY, original_name VARCHAR(255), title VARCHAR(255), category_id BIGINT, " +
                "stored_name VARCHAR(255), url VARCHAR(500), path VARCHAR(500), type VARCHAR(50), size BIGINT, create_time TIMESTAMP)");
        db.execute("CREATE TABLE media_category(id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(50) UNIQUE, slug VARCHAR(100) UNIQUE, " +
                "description VARCHAR(200), create_time TIMESTAMP, update_time TIMESTAMP)");
        db.execute("CREATE TABLE content_revision(id BIGINT AUTO_INCREMENT PRIMARY KEY, kind VARCHAR(16), resource_id BIGINT, owner_id BIGINT, title VARCHAR(200), content CLOB, metadata CLOB, create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        db.execute("CREATE TABLE gallery_frame(id BIGINT AUTO_INCREMENT PRIMARY KEY, frame_id VARCHAR(32) UNIQUE, image_url VARCHAR(512), label VARCHAR(255), create_time TIMESTAMP, update_time TIMESTAMP)");
        createAdmin();
    }

    private void createAdmin() {
        db.update("INSERT INTO user(username,password,nickname,role) VALUES(?,?,?,?)", "admin", passwords.encode("original123"), "Admin", "admin");
    }

    private String login(String password) throws Exception {
        var response = mvc.perform(post("/api/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("username", "admin", "password", password))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200)).andReturn();
        return json.readTree(response.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    @Test
    void changingPasswordAndLogoutRevokePreviousTokens() throws Exception {
        String old = login("original123");
        mvc.perform(put("/api/v1/admin/profile/password").header("Authorization", "Bearer " + old)
                .contentType(MediaType.APPLICATION_JSON).content("{\"oldPassword\":\"original123\",\"newPassword\":\"replacement123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(get("/api/v1/admin/articles").header("Authorization", "Bearer " + old)).andExpect(status().isUnauthorized());
        String fresh = login("replacement123");
        mvc.perform(get("/api/v1/admin/articles").header("Authorization", "Bearer " + fresh)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/admin/auth/logout").header("Authorization", "Bearer " + fresh)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/articles").header("Authorization", "Bearer " + fresh)).andExpect(status().isUnauthorized());
    }

    @Test
    void currentDatabaseRoleOverridesRoleInToken() throws Exception {
        String token = login("original123");
        db.update("UPDATE user SET role='user' WHERE username='admin'");
        mvc.perform(get("/api/v1/admin/articles").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
    }

    @Test
    void deletedArticleCanBeRestoredAndMissingRestoreIsReported() {
        db.update("INSERT INTO article(id,title,slug,content_md,content_html,deleted) VALUES(1,'Deleted','deleted','','',1)");
        articles.restore(1L);
        assertEquals(0, db.queryForObject("SELECT deleted FROM article WHERE id=1", Integer.class));
        assertThrows(com.xiaolai.blog.common.exception.BlogException.class, () -> articles.restore(1L));
    }

    @Test
    void publicPaginationFiltersInDatabaseAndOmitsBody() throws Exception {
        db.update("INSERT INTO category(id,name,slug) VALUES(1,'Java','java')");
        db.update("INSERT INTO tag(id,name,slug) VALUES(1,'Spring','spring')");
        for (int i = 1; i <= 3; i++) {
            db.update("INSERT INTO article(id,title,slug,content_md,content_html,category_id,status,is_top,deleted,create_time) VALUES(?,?,?,'long body','long body',1,1,0,0,'2026-01-01 12:00:00')", i, "Match " + i, "post-" + i);
            db.update("INSERT INTO article_tag VALUES(?, ?, 1)", i, i);
        }
        mvc.perform(get("/api/v1/articles").param("page", "2").param("size", "1").param("category", "java").param("tag", "spring").param("keyword", "Match"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.list.length()").value(1)).andExpect(jsonPath("$.data.list[0].slug").value("post-2"))
                .andExpect(jsonPath("$.data.list[0].contentMd").doesNotExist())
                .andExpect(jsonPath("$.data.list[0].summary").value("long body"))
                .andExpect(jsonPath("$.data.list[0].tags[0].slug").value("spring"));
        mvc.perform(get("/api/v1/articles").param("page", "-1")).andExpect(jsonPath("$.code").value(422));
        mvc.perform(get("/api/v1/articles").param("size", "10000")).andExpect(jsonPath("$.code").value(422));
        mvc.perform(get("/api/v1/articles/post-2/navigation"))
                .andExpect(jsonPath("$.data.previous.slug").value("post-1"))
                .andExpect(jsonPath("$.data.next.slug").value("post-3"));
    }

    @Test
    void articleDetailReRendersLegacyMarkdownBeforeReturningHtml() throws Exception {
        db.update("INSERT INTO article(id,title,slug,content_md,content_html,status,deleted,create_time) VALUES(1,'Unsafe','unsafe','<script>alert(1)</script> **safe**','<script>alert(1)</script>',1,0,CURRENT_TIMESTAMP)");

        mvc.perform(get("/api/v1/articles/unsafe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contentHtml").value(org.hamcrest.Matchers.containsString("&lt;script&gt;")))
                .andExpect(jsonPath("$.data.contentHtml").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("<script>"))));
    }

    @Test
    void galleryValidatesPaginationAndNeverExposesStoragePaths() throws Exception {
        db.update("INSERT INTO media(id,original_name,title,category_id,stored_name,url,path,type,size,create_time) " +
                "VALUES(1,'photo.jpg','Photo',1,'generated.jpg','/uploads/photo.jpg','/tmp/blog/uploads/photo.jpg','image/jpeg',12,CURRENT_TIMESTAMP)");

        mvc.perform(get("/api/v1/gallery/images").param("page", "0")).andExpect(jsonPath("$.code").value(422));
        mvc.perform(get("/api/v1/gallery/images").param("size", "-1")).andExpect(jsonPath("$.code").value(422));
        mvc.perform(get("/api/v1/gallery/images").param("page", "1").param("size", "20"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
                .andExpect(jsonPath("$.data.list[0].url").value("/uploads/photo.jpg"))
                .andExpect(jsonPath("$.data.list[0].path").doesNotExist())
                .andExpect(jsonPath("$.data.list[0].storedName").doesNotExist());
    }

    @Test
    void galleryFrameMappingsAcceptOnlyKnownFramesAndLocalUploads() throws Exception {
        String token = login("original123");
        mvc.perform(put("/api/v1/admin/gallery-frames").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"frameId\":\"unknown-9\",\"imageUrl\":\"https://example.com/a.jpg\"}]"))
                .andExpect(jsonPath("$.code").value(422));
        mvc.perform(put("/api/v1/admin/gallery-frames").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"frameId\":\"left-1\",\"imageUrl\":\"/uploads/2026/12/a.jpg\",\"label\":\"A\"}]"))
                .andExpect(jsonPath("$.code").value(200));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM gallery_frame", Integer.class));

        mvc.perform(put("/api/v1/admin/gallery-frames").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"frameId\":\"left-1\",\"imageUrl\":\"/uploads/2026/12/a.jpg\"},{\"frameId\":\"left-1\",\"imageUrl\":\"/uploads/2026/12/b.jpg\"}]"))
                .andExpect(jsonPath("$.code").value(422));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM gallery_frame", Integer.class));
    }

    @Test
    void malformedGalleryFrameItemDoesNotSilentlyDeleteExistingMappings() throws Exception {
        String token = login("original123");
        mvc.perform(put("/api/v1/admin/gallery-frames").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"frameId\":\"left-1\",\"imageUrl\":\"/uploads/2026/12/a.jpg\",\"label\":\"A\"}]"))
                .andExpect(jsonPath("$.code").value(200));
        mvc.perform(put("/api/v1/admin/gallery-frames").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"frameId\":\"left-1\",\"imageUrl\":\"/uploads/2026/12/a.jpg\"},{\"frameId\":\"\",\"imageUrl\":\"\"}]"))
                .andExpect(jsonPath("$.code").value(422));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM gallery_frame", Integer.class));
    }

    @Test
    void archivesReturnOneGroupedLightweightPayloadWithGeneratedSummary() throws Exception {
        db.update("INSERT INTO category(id,name,slug) VALUES(1,'Java','java')");
        db.update("INSERT INTO article(id,title,slug,summary,content_md,content_html,category_id,status,is_top,deleted,create_time) " +
                "VALUES(1,'Archive','archive','','# Heading Body text','<h1>Heading</h1><p>Body text</p>',1,1,0,0,'2026-01-15 10:00:00')");

        mvc.perform(get("/api/v1/archives"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.archives['2026-01'].length()").value(1))
                .andExpect(jsonPath("$.data.archives['2026-01'][0].summary").value("Heading Body text"))
                .andExpect(jsonPath("$.data.archives['2026-01'][0].contentMd").doesNotExist())
                .andExpect(jsonPath("$.data.archives['2026-01'][0].contentHtml").doesNotExist());
    }

    @Test
    void categoryAndTagCountsIgnoreScheduledArticles() throws Exception {
        db.update("INSERT INTO category(id,name,slug) VALUES(1,'Java','java')");
        db.update("INSERT INTO tag(id,name,slug) VALUES(1,'Spring','spring')");
        db.update("INSERT INTO article(id,title,slug,content_md,content_html,category_id,status,is_top,deleted,publish_at) " +
                "VALUES(1,'Published','published','','',1,1,0,0,NULL)");
        db.update("INSERT INTO article(id,title,slug,content_md,content_html,category_id,status,is_top,deleted,publish_at) " +
                "VALUES(2,'Future','future','','',1,1,0,0,?)", java.time.LocalDateTime.now().plusDays(1));
        db.update("INSERT INTO article_tag(id,article_id,tag_id) VALUES(1,1,1)");
        db.update("INSERT INTO article_tag(id,article_id,tag_id) VALUES(2,2,1)");

        mvc.perform(get("/api/v1/categories")).andExpect(jsonPath("$.data[0].articleCount").value(1));
        mvc.perform(get("/api/v1/tags")).andExpect(jsonPath("$.data[0].articleCount").value(1));
    }

    @Test
    void categorySlugIsValidatedAndGeneratedWhenBlank() throws Exception {
        String token = login("original123");
        mvc.perform(post("/api/v1/admin/categories").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Java\",\"slug\":\"bad slug\"}"))
                .andExpect(jsonPath("$.code").value(422));
        var created = mvc.perform(post("/api/v1/admin/categories").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Java Notes\",\"slug\":\"\"}"))
                .andExpect(jsonPath("$.data.slug").value("java-notes")).andReturn();
        long id = json.readTree(created.getResponse().getContentAsString()).path("data").path("id").asLong();
        mvc.perform(put("/api/v1/admin/categories/" + id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Renamed\"}"))
                .andExpect(jsonPath("$.data.slug").value("java-notes"));
    }

    @Test
    void mediaCategorySlugAndUniquenessAreValidated() throws Exception {
        String token = login("original123");
        mvc.perform(post("/api/v1/admin/media-categories").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bad\",\"slug\":\"bad slug\"}"))
                .andExpect(jsonPath("$.code").value(422));
        mvc.perform(post("/api/v1/admin/media-categories").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Photos\",\"slug\":\"photos\"}"))
                .andExpect(jsonPath("$.code").value(200));
        mvc.perform(post("/api/v1/admin/media-categories").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Other\",\"slug\":\"photos\"}"))
                .andExpect(jsonPath("$.code").value(422));
    }

    @Test
    void mediaUpdateRejectsUnknownCategory() throws Exception {
        db.update("INSERT INTO media(id,original_name,title,category_id,stored_name,url,path,type,size) VALUES(1,'photo.jpg','Photo',NULL,'generated.jpg','/uploads/photo.jpg','/tmp/blog/uploads/photo.jpg','image/jpeg',12)");
        String token = login("original123");
        mvc.perform(put("/api/v1/admin/files/1").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Photo\",\"categoryId\":999}"))
                .andExpect(jsonPath("$.code").value(422));
    }

    @Test
    void musicUploadRejectsOversizedMetadataBeforeWritingFiles() throws Exception {
        String token = login("original123");
        mvc.perform(multipart("/api/v1/admin/music/upload")
                        .file(new MockMultipartFile("audio", "track.mp3", "audio/mpeg", "fake".getBytes()))
                        .param("title", "x".repeat(101))
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(422));
    }

    @Test
    void commentRepliesMustTargetAnApprovedParentInTheSameArticle() throws Exception {
        db.update("INSERT INTO article(id,title,slug,content_md,content_html,status,deleted) VALUES(1,'One','one','','',1,0)");
        db.update("INSERT INTO article(id,title,slug,content_md,content_html,status,deleted) VALUES(2,'Two','two','','',1,0)");
        db.update("INSERT INTO comment(id,article_id,nickname,email,content_md,content_html,status,is_admin) " +
                "VALUES(10,2,'Reader','reader@example.com','parent','',1,0)");
        String body = "{\"nickname\":\"Reader\",\"email\":\"reader@example.com\",\"contentMd\":\"reply\",\"parentId\":10}";

        mvc.perform(post("/api/v1/articles/one/comments").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value(422));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM comment WHERE parent_id=10", Integer.class));
    }

    @Test
    void adminCommentPaginationRejectsInvalidBounds() throws Exception {
        String token = login("original123");
        mvc.perform(get("/api/v1/admin/comments").header("Authorization", "Bearer " + token)
                        .param("page", "0").param("size", "101"))
                .andExpect(jsonPath("$.code").value(422));
    }

    @Test
    void swaggerEndpointsAreNeverPublic() throws Exception {
        mvc.perform(get("/api-docs")).andExpect(status().isUnauthorized());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isUnauthorized());
    }

    @Test
    void deletingCommentParentAlsoDeletesItsReplies() throws Exception {
        db.update("INSERT INTO article(id,title,slug,content_md,content_html,status,deleted) VALUES(1,'One','one','','',1,0)");
        db.update("INSERT INTO comment(id,article_id,nickname,email,content_md,content_html,status,is_admin) " +
                "VALUES(1,1,'Reader','reader@example.com','parent','',1,0)");
        db.update("INSERT INTO comment(id,article_id,parent_id,nickname,email,content_md,content_html,status,is_admin) " +
                "VALUES(2,1,1,'Admin','admin@example.com','reply','',1,1)");

        mvc.perform(delete("/api/v1/admin/comments/1").header("Authorization", "Bearer " + login("original123")))
                .andExpect(jsonPath("$.code").value(200));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM comment", Integer.class));
    }

    @Test
    void scheduledArticlesStayPrivateAcrossPublicRoutesAndSeriesIsOrdered() throws Exception {
        for (int i=1;i<=3;i++) db.update("INSERT INTO article(id,title,slug,content_md,content_html,status,is_top,views,series_name,series_order,publish_at,create_time) VALUES(?,?,?,'body','body',1,1,0,'Course',?,?,CURRENT_TIMESTAMP)", i,"Post "+i,"scheduled-"+i,4-i,i==3?java.time.LocalDateTime.now().plusDays(1):null);
        mvc.perform(get("/api/v1/articles")).andExpect(jsonPath("$.data.total").value(2));
        mvc.perform(get("/api/v1/articles/top")).andExpect(jsonPath("$.data.length()").value(2));
        mvc.perform(get("/api/v1/articles/scheduled-3")).andExpect(jsonPath("$.code").value(404));
        mvc.perform(get("/api/v1/articles/scheduled-3/navigation")).andExpect(jsonPath("$.code").value(404));
        mvc.perform(get("/api/v1/articles/scheduled-3/comments")).andExpect(jsonPath("$.code").value(404));
        mvc.perform(get("/api/v1/series/articles").param("name","Course")).andExpect(jsonPath("$.data.length()").value(2)).andExpect(jsonPath("$.data[0].slug").value("scheduled-2"));
        mvc.perform(get("/api/v1/rss")).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("scheduled-3"))));
        db.update("UPDATE article SET publish_at=? WHERE id=3",java.time.LocalDateTime.now().minusMinutes(1));
        mvc.perform(get("/api/v1/articles/scheduled-3")).andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void articleHistoryRestoresContentAsDraft() throws Exception {
        var dto=new com.xiaolai.blog.dto.ArticleDTO(); dto.setTitle("Before"); dto.setContentMd("Original body"); dto.setStatus(1);
        var article=articles.create(dto); dto.setTitle("After"); dto.setContentMd("New body"); articles.update(article.getId(),dto);
        long revision=db.queryForObject("SELECT id FROM content_revision WHERE kind='article'",Long.class);
        mvc.perform(post("/api/v1/admin/articles/"+article.getId()+"/revisions/"+revision+"/restore").header("Authorization","Bearer "+login("original123"))).andExpect(jsonPath("$.data.status").value(0)).andExpect(jsonPath("$.data.contentMd").value("Original body"));
        mvc.perform(get("/api/v1/articles/"+article.getSlug())).andExpect(jsonPath("$.code").value(404));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM content_revision WHERE kind='article'",Integer.class));
    }

}
