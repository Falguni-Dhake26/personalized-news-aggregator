package com.falguni.news.service;

import com.falguni.news.config.NewsProperties;
import com.falguni.news.model.AppUser;
import com.falguni.news.repo.UserRepository;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository users;
    private final NewsProperties properties;

    public UserService(UserRepository users, NewsProperties properties) {
        this.users = users;
        this.properties = properties;
    }

    /** Called after login. Saves the user in our database the first time. */
    public AppUser getOrCreate(String uid, String email) {
        return users.findByFirebaseUid(uid).orElseGet(() -> {
            try {
                return users.save(new AppUser(uid, email));
            } catch (DataIntegrityViolationException e) {
                // Two requests came together and the other one saved the user first.
                return byUid(uid);
            }
        });
    }

    public AppUser byUid(String uid) {
        return users.findByFirebaseUid(uid).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @Transactional
    public void changeInterests(String uid, Set<String> interests) {
        if (!properties.categories().containsAll(interests)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown category");
        }
        AppUser user = byUid(uid);
        user.getInterests().clear();
        user.getInterests().addAll(interests);
    }
}
