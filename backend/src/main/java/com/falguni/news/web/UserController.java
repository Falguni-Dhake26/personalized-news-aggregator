package com.falguni.news.web;

import com.falguni.news.config.NewsProperties;
import com.falguni.news.model.AppUser;
import com.falguni.news.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class UserController {

    public record InterestsRequest(@NotNull Set<String> interests) {
    }

    public record Me(String email, Set<String> interests, List<String> categories) {
    }

    private final UserService users;
    private final NewsProperties properties;

    public UserController(UserService users, NewsProperties properties) {
        this.users = users;
        this.properties = properties;
    }

    @GetMapping
    public Me me(Authentication login) {
        AppUser user = users.getOrCreate(login.getName(), (String) login.getCredentials());
        return new Me(user.getEmail(), user.getInterests(), properties.categories());
    }

    @PutMapping("/interests")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void interests(@Valid @RequestBody InterestsRequest request, Authentication login) {
        users.changeInterests(login.getName(), request.interests());
    }
}
