package com.falguni.news.model;

import com.falguni.news.core.Recommender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "articles", indexes = @Index(name = "idx_article_published", columnList = "published_at"))
public class Article {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1200)
    private String title;

    @Column(length = 2400)
    private String summary;

    @Column(nullable = false, unique = true, length = 700)
    private String link;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "source_name", nullable = false, length = 80)
    private String source;

    @Column(nullable = false, length = 30)
    private String category;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    protected Article() {
    }

    public Article(String title, String summary, String link, String imageUrl, String source, String category, Instant publishedAt) {
        this.title = title;
        this.summary = summary;
        this.link = link;
        this.imageUrl = imageUrl;
        this.source = source;
        this.category = category;
        this.publishedAt = publishedAt;
    }

    public Recommender.Doc toDoc() {
        return new Recommender.Doc(id, title, category, publishedAt);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public String getLink() { return link; }
    public String getImageUrl() { return imageUrl; }
    public String getSource() { return source; }
    public String getCategory() { return category; }
    public Instant getPublishedAt() { return publishedAt; }
}
