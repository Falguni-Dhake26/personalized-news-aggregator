package com.falguni.news.service;

import com.falguni.news.core.Recommender;
import com.falguni.news.core.TextTools;
import com.falguni.news.model.ActionType;
import com.falguni.news.model.AppUser;
import com.falguni.news.model.Article;
import com.falguni.news.model.UserAction;
import com.falguni.news.repo.ArticleRepository;
import com.falguni.news.repo.UserActionRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NewsService {

    private static final int PAGE_SIZE = 12;

    /** The data sent to the web page for one article card. */
    public record ArticleView(Long id, String title, String summary, String link, String imageUrl, String source,
                              String category, Instant publishedAt, boolean saved, boolean read, String reason) {
    }

    public record Stats(int read, int saved, int hidden, Map<String, Long> readsPerCategory) {
    }

    private final ArticleRepository articles;
    private final UserActionRepository actions;
    private final UserService users;

    public NewsService(ArticleRepository articles, UserActionRepository actions, UserService users) {
        this.articles = articles;
        this.actions = actions;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<ArticleView> personalFeed(String uid, int page) {
        AppUser user = users.byUid(uid);
        List<Article> read = list(user, ActionType.READ);
        List<Article> saved = list(user, ActionType.SAVE);
        List<Article> hidden = list(user, ActionType.HIDE);
        Set<Long> hiddenIds = ids(hidden);

        List<Article> recent = articles.findByPublishedAtAfterOrderByPublishedAtDesc(
                        Instant.now().minus(Duration.ofDays(7)), PageRequest.of(0, 500))
                .stream().filter(article -> !hiddenIds.contains(article.getId())).toList();
        Map<Long, Article> byId = recent.stream().collect(Collectors.toMap(Article::getId, Function.identity()));
        List<Recommender.Doc> liked = Stream.concat(read.stream(), saved.stream()).distinct().map(Article::toDoc).toList();

        return Recommender.rank(recent.stream().map(Article::toDoc).toList(), user.getInterests(),
                        liked, hidden.stream().map(Article::toDoc).toList(), Instant.now())
                .stream()
                .skip((long) page * PAGE_SIZE).limit(PAGE_SIZE)
                .map(scored -> view(byId.get(scored.id()), ids(saved), ids(read), scored.reason()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ArticleView> search(String uid, String category, String text, int page) {
        AppUser user = users.byUid(uid);
        String cleanText = text.trim().toLowerCase(Locale.ROOT).replaceAll("[%_]", "");
        String pattern = cleanText.isEmpty() ? "%" : "%" + cleanText + "%";
        Set<Long> saved = ids(list(user, ActionType.SAVE));
        Set<Long> read = ids(list(user, ActionType.READ));
        return articles.search(category, pattern, PageRequest.of(page, PAGE_SIZE)).stream()
                .map(article -> view(article, saved, read, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<ArticleView> saved(String uid) {
        AppUser user = users.byUid(uid);
        List<Article> saved = list(user, ActionType.SAVE);
        Set<Long> read = ids(list(user, ActionType.READ));
        return saved.stream().map(article -> view(article, ids(saved), read, null)).toList();
    }

    @Transactional
    public void addAction(String uid, Long articleId, ActionType type) {
        AppUser user = users.byUid(uid);
        Article article = articles.findById(articleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found"));
        if (actions.findByUserIdAndArticleIdAndType(user.getId(), articleId, type).isEmpty()) {
            actions.save(new UserAction(user, article, type));
        }
    }

    @Transactional
    public void removeAction(String uid, Long articleId, ActionType type) {
        AppUser user = users.byUid(uid);
        actions.findByUserIdAndArticleIdAndType(user.getId(), articleId, type).ifPresent(actions::delete);
    }

    @Transactional(readOnly = true)
    public List<String> trending() {
        return TextTools.trending(articles.findByPublishedAtAfterOrderByPublishedAtDesc(
                Instant.now().minus(Duration.ofDays(1)), PageRequest.of(0, 300))
                .stream().map(Article::getTitle).toList(), 10);
    }

    @Transactional(readOnly = true)
    public long latestId() {
        return articles.findFirstByOrderByIdDesc().map(Article::getId).orElse(0L);
    }

    @Transactional(readOnly = true)
    public Stats stats(String uid) {
        AppUser user = users.byUid(uid);
        List<Article> read = list(user, ActionType.READ);
        Map<String, Long> perCategory = read.stream()
                .collect(Collectors.groupingBy(Article::getCategory, TreeMap::new, Collectors.counting()));
        return new Stats(read.size(), list(user, ActionType.SAVE).size(), list(user, ActionType.HIDE).size(), perCategory);
    }

    private List<Article> list(AppUser user, ActionType type) {
        return actions.findLatest(user.getId(), type, PageRequest.of(0, 200)).stream().map(UserAction::getArticle).toList();
    }

    private static Set<Long> ids(List<Article> list) {
        return list.stream().map(Article::getId).collect(Collectors.toCollection(HashSet::new));
    }

    private static ArticleView view(Article a, Set<Long> saved, Set<Long> read, String reason) {
        return new ArticleView(a.getId(), a.getTitle(), a.getSummary(), a.getLink(), a.getImageUrl(), a.getSource(),
                a.getCategory(), a.getPublishedAt(), saved.contains(a.getId()), read.contains(a.getId()), reason);
    }
}
