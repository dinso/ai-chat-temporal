package com.example.chat.auth;

import com.example.chat.auth.AuthDtos.AuthResponse;
import com.example.chat.auth.AuthDtos.UserView;
import com.example.chat.user.User;
import com.example.chat.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    /** Compared against when the email is unknown, so "no such user" costs the same as "wrong password". */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.dummyHash = encoder.encode("not-a-real-password");
    }

    public AuthResponse register(String email, String password) {
        String normalized = normalize(email);
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 bytes.");
        }
        try {
            User user = users.insert(normalized, encoder.encode(password));
            return respond(user);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
    }

    public AuthResponse login(String email, String password) {
        var found = users.findByEmail(normalize(email));
        boolean tooLong = password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
        String hash = found.map(User::passwordHash).orElse(dummyHash);
        boolean matches = !tooLong && encoder.matches(password, hash);
        if (found.isEmpty() || !matches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        return respond(found.get());
    }

    public UserView me(java.util.UUID userId) {
        User user = users.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists."));
        return new UserView(user.id(), user.email());
    }

    private AuthResponse respond(User user) {
        return new AuthResponse(jwt.issue(user), new UserView(user.id(), user.email()));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
