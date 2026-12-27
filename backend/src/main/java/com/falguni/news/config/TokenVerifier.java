package com.falguni.news.config;

/** Checks a login token and returns the user inside it. */
public interface TokenVerifier {

    record LoginUser(String uid, String email) {
    }

    /** Throws an exception when the token is wrong or expired. */
    LoginUser verify(String token) throws Exception;
}
