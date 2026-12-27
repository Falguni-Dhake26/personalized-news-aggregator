package com.falguni.news.repo;

import com.falguni.news.model.Article;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArticleRepository extends JpaRepository<Article, Long> {
    boolean existsByLink(String link);

    Optional<Article> findFirstByOrderByIdDesc();

    List<Article> findByPublishedAtAfterOrderByPublishedAtDesc(Instant after, Pageable page);

    /** category "all" means every category, text "%" means any text. */
    @Query("""
            select a from Article a
            where (:category = 'all' or a.category = :category)
              and (lower(a.title) like :text or lower(a.summary) like :text)
            order by a.publishedAt desc, a.id desc
            """)
    List<Article> search(@Param("category") String category, @Param("text") String text, Pageable page);
}
