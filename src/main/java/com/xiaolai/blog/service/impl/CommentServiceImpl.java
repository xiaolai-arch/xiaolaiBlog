package com.xiaolai.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiaolai.blog.common.exception.BlogException;
import com.xiaolai.blog.dto.CommentDTO;
import com.xiaolai.blog.entity.Comment;
import com.xiaolai.blog.mapper.CommentMapper;
import com.xiaolai.blog.service.CommentService;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class CommentServiceImpl implements CommentService {

    private final CommentMapper commentMapper;
    private final Parser parser;
    private final HtmlRenderer htmlRenderer;

    public CommentServiceImpl(CommentMapper commentMapper) {
        this.commentMapper = commentMapper;
        this.parser = Parser.builder().build();
        // Comments come from anonymous visitors: never pass raw HTML through, and drop javascript:/data: URLs.
        this.htmlRenderer = HtmlRenderer.builder()
                .escapeHtml(true)
                .sanitizeUrls(true)
                .build();
    }

    @Override
    public Comment create(Long articleId, CommentDTO dto) {
        if (dto.getParentId() != null) {
            Comment parent = commentMapper.selectById(dto.getParentId());
            if (parent == null || parent.getParentId() != null
                    || !parent.getArticleId().equals(articleId)
                    || !Integer.valueOf(1).equals(parent.getStatus())) {
                throw new BlogException(422, "只能回复当前文章中已通过审核的一级评论");
            }
        }
        Comment comment = new Comment();
        comment.setArticleId(articleId);
        comment.setParentId(dto.getParentId());
        comment.setNickname(dto.getNickname());
        comment.setEmail(dto.getEmail());
        comment.setWebsite(dto.getWebsite());
        comment.setContentMd(dto.getContentMd());
        comment.setContentHtml(renderHtml(dto.getContentMd()));
        comment.setStatus(0); // pending
        comment.setIsAdmin(0);
        commentMapper.insert(comment);
        return comment;
    }

    @Override
    public List<Comment> getApprovedByArticleId(Long articleId) {
        List<Comment> comments = commentMapper.selectApprovedByArticleId(articleId);
        for (Comment comment : comments) {
            toPublicView(comment);
            List<Comment> replies = commentMapper.selectRepliesByParentId(comment.getId());
            replies.forEach(this::toPublicView);
            comment.setReplies(replies);
        }
        return comments;
    }

    /** Re-render from Markdown (so the safe renderer also covers old rows) and strip private fields. */
    private void toPublicView(Comment comment) {
        comment.setContentHtml(renderHtml(comment.getContentMd()));
        comment.setContentMd(null);
        comment.setEmailHash(emailHash(comment.getEmail()));
        comment.setEmail(null);
    }

    static String emailHash(String email) {
        if (email == null || email.isBlank()) return null;
        return DigestUtils.md5DigestAsHex(email.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Page<Comment> getAdminComments(int page, int size, Integer status) {
        if (page < 1 || size < 1 || size > 100) {
            throw new BlogException(422, "page must be positive and size must be between 1 and 100");
        }
        Page<Comment> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Comment::getStatus, status);
        }
        wrapper.orderByDesc(Comment::getCreateTime);
        return commentMapper.selectPage(pageObj, wrapper);
    }

    @Override
    public void approve(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) throw new BlogException(404, "Comment not found");
        comment.setStatus(1);
        commentMapper.updateById(comment);
    }

    @Override
    public void reject(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) throw new BlogException(404, "Comment not found");
        comment.setStatus(2);
        commentMapper.updateById(comment);
    }

    @Override
    public void markSpam(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) throw new BlogException(404, "Comment not found");
        comment.setStatus(3);
        commentMapper.updateById(comment);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void delete(Long id) {
        commentMapper.deleteRepliesByParentId(id);
        commentMapper.deleteById(id);
    }

    @Override
    public void reply(Long commentId, String content) {
        if (content == null || content.isBlank()) {
            throw new BlogException(422, "回复内容不能为空");
        }
        Comment parent = commentMapper.selectById(commentId);
        if (parent == null) throw new BlogException(404, "Comment not found");

        Comment reply = new Comment();
        reply.setArticleId(parent.getArticleId());
        reply.setParentId(commentId);
        reply.setNickname("Admin");
        reply.setEmail("admin@xiaolai.com");
        reply.setContentMd(content);
        reply.setContentHtml(renderHtml(content));
        reply.setStatus(1); // auto approve for admin
        reply.setIsAdmin(1);
        commentMapper.insert(reply);
    }

    String renderHtml(String md) {
        if (md == null) return "";
        Node document = parser.parse(md);
        return htmlRenderer.render(document);
    }
}
