package com.falguni.news.repo;

import com.falguni.news.model.ActionType;
import com.falguni.news.model.UserAction;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserActionRepository extends JpaRepository<UserAction, Long> {

    @Query("""
            select u from UserAction u join fetch u.article
            where u.user.id = :userId and u.type = :type
            order by u.createdAt desc
            """)
    List<UserAction> findLatest(@Param("userId") Long userId, @Param("type") ActionType type, Pageable page);

    Optional<UserAction> findByUserIdAndArticleIdAndType(Long userId, Long articleId, ActionType type);
}
