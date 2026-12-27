package com.falguni.news.web;

import com.falguni.news.model.ActionType;
import com.falguni.news.service.AiService;
import com.falguni.news.service.NewsService;
import com.falguni.news.service.NewsService.ArticleView;
import com.falguni.news.service.NewsService.Stats;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService news;
    private final AiService ai;

    public NewsController(NewsService news, AiService ai) {
        this.news = news;
        this.ai = ai;
    }

    @GetMapping("/feed")
    public List<ArticleView> feed(@RequestParam(name = "page", defaultValue = "0") int page, Principal principal) {
        return news.personalFeed(principal.getName(), Math.max(0, page));
    }

    @GetMapping
    public List<ArticleView> search(@RequestParam(name = "category", defaultValue = "all") String category,
                                    @RequestParam(name = "q", defaultValue = "") String text,
                                    @RequestParam(name = "page", defaultValue = "0") int page, Principal principal) {
        return news.search(principal.getName(), category, text, Math.max(0, page));
    }

    @GetMapping("/saved")
    public List<ArticleView> saved(Principal principal) {
        return news.saved(principal.getName());
    }

    @GetMapping("/trending")
    public List<String> trending() {
        return news.trending();
    }

    @GetMapping("/stats")
    public Stats stats(Principal principal) {
        return news.stats(principal.getName());
    }

    /** The page asks this every minute to find out if new articles have arrived. */
    @GetMapping("/latest-id")
    public Map<String, Long> latestId() {
        return Map.of("id", news.latestId());
    }

    @PostMapping("/{id}/explain")
    public Map<String, String> explain(@PathVariable("id") Long id,
                                       @RequestParam(name = "language", defaultValue = "English") String language) {
        return Map.of("text", ai.explain(id, language));
    }

    /** type is READ, SAVE or HIDE. */
    @PutMapping("/{id}/actions/{type}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@PathVariable("id") Long id, @PathVariable("type") ActionType type, Principal principal) {
        news.addAction(principal.getName(), id, type);
    }

    @DeleteMapping("/{id}/actions/{type}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable("id") Long id, @PathVariable("type") ActionType type, Principal principal) {
        news.removeAction(principal.getName(), id, type);
    }
}
