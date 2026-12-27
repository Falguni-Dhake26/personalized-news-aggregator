package com.falguni.news.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/** One row means: this user read, saved or hid this article. */
@Entity
@Table(name = "user_actions", uniqueConstraints = @UniqueConstraint(
        name = "uk_user_article_action", columnNames = {"user_id", "article_id", "action_type"}))
public class UserAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "article_id")
    private Article article;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 10)
    private ActionType type;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserAction() {
    }

    public UserAction(AppUser user, Article article, ActionType type) {
        this.user = user;
        this.article = article;
        this.type = type;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public Article getArticle() { return article; }
    public ActionType getType() { return type; }
    public Instant getCreatedAt() { return createdAt; }
}
