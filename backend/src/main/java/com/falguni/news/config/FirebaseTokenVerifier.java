package com.falguni.news.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import java.io.IOException;
import org.springframework.stereotype.Component;

/** Uses the Firebase Admin SDK to check the token sent by React. */
@Component
public class FirebaseTokenVerifier implements TokenVerifier {

    @Override
    public LoginUser verify(String token) throws Exception {
        FirebaseToken decoded = FirebaseAuth.getInstance(app()).verifyIdToken(token);
        return new LoginUser(decoded.getUid(), decoded.getEmail());
    }

    /** Reads the key file named in the GOOGLE_APPLICATION_CREDENTIALS environment variable. */
    private static synchronized FirebaseApp app() throws IOException {
        if (FirebaseApp.getApps().isEmpty()) {
            return FirebaseApp.initializeApp(FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.getApplicationDefault()).build());
        }
        return FirebaseApp.getInstance();
    }
}
