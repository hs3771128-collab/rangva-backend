package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.services.UserDetailsImpl;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Key;
import java.util.Date;

//This is the where all the helper methods will exist for Jwt

@Component
public class JwtUtils {
    //Getting JWT Form Header
    public static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${spring.app.jwtSecret}")
    private String jwtSecret;

    private volatile SecretKey cachedKey;

    @Value("${spring.app.jwtExpirationMs}")
    private int jwtExpirationMs;

    @Value("${spring.ecom.app.jwtCookieName}")
    private String jwtCookie;

    @Value("${app.auth.cookie-same-site:Lax}")
    private String cookieSameSite;

    @Value("${app.auth.cookie-secure:false}")
    private boolean cookieSecure;

      //Now we don't need this method bez the cookie will be like jwt token will be passed in the form of cookie and not in form of header
//    public String getJwtFromHeader(HttpServletRequest request){
//        String bearerToken = request.getHeader("Authorization");
//        logger.debug("Authorization Header: {}", bearerToken);
//        if(bearerToken != null && bearerToken.startsWith("Bearer ")){
//            return bearerToken.substring(7); //Remove Bearer prefix
//        }
//        return null;
//    }
    // This method will extract jwt cookie, jwt token from the browser cookie using jwtCookie if cookie exists then it will return other return null
    public String getJwtFromCookies(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, jwtCookie);
        if (cookie != null) {
            //System.out.println("COOKIE: " + cookie.getValue()); This will print tokens in console
            return cookie.getValue();
        } else  {
            return null;
        }
    }

    public String getJwtFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    public ResponseCookie generateJwtCookie(UserDetailsImpl userPrincipal) {
        String jwt = generateTokenFromUsername(userPrincipal.getUsername());
        ResponseCookie cookie = ResponseCookie.from(jwtCookie, jwt)
                .path("/api")
                .maxAge(24 * 60 * 60) //This is valid for 1 day
                .httpOnly(false)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .build();
        return cookie;
    }

    //When this is called or When with this kind of cookie send to the frontend. the cookie that existed previously is overridden
    //by this below and also this one doesn't have token so, the user is signout
    public ResponseCookie getCleanCookie() {
        ResponseCookie cookie = ResponseCookie.from(jwtCookie, null)
                .path("/api")
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .build();
        return cookie;
    }

    //Generating Token From Username
    public String generateTokenFromUsername(String username) {
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(key())
                .compact();
    }
    //Getting Username from Jwt Token  //This Below method is reverse of above method
    public String getUsernameFromJWTToken(String token){
        return Jwts.parser()
                .verifyWith((SecretKey) key())
                .build().parseSignedClaims(token)
                .getPayload().getSubject();
    }
    //Generate Signing Key. The key is derived once and cached so every request
    //uses the same key even when the configured secret is blank.
    public Key key() {
        SecretKey key = cachedKey;
        if (key == null) {
            synchronized (this) {
                key = cachedKey;
                if (key == null) {
                    key = buildKey(jwtSecret);
                    cachedKey = key;
                }
            }
        }
        return key;
    }

    /**
     * Accepts a Base64 secret (the original format) or any long random string.
     * An empty secret produces a random per-startup key, which keeps local dev
     * working without shipping a known secret in git. Production must set
     * SPRING_APP_JWTSECRET.
     */
    private static SecretKey buildKey(String secret) {
        if (secret == null || secret.isBlank()) {
            logger.warn("SPRING_APP_JWTSECRET is not set - using a random JWT key for this run. " +
                    "Tokens will be invalid after a restart.");
            return Jwts.SIG.HS256.key().build();
        }
        byte[] bytes = null;
        try {
            byte[] decoded = Decoders.BASE64.decode(secret);
            if (decoded.length >= 32) {
                bytes = decoded;
            }
        } catch (RuntimeException ignored) {
            // Not Base64 - fall through to the raw string.
        }
        if (bytes == null) {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 32) {
            try {
                bytes = MessageDigest.getInstance("SHA-256").digest(bytes);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("SHA-256 is not available", e);
            }
        }
        return Keys.hmacShaKeyFor(bytes);
    }
    //Validate JTW Token
    /**
     * Invalid, malformed and expired tokens are ordinary client events (stale
     * localStorage / expired login), so they are logged at debug level. The
     * request-level 401 is logged once by AuthEntryPointJwt with its path.
     */
    public boolean validateJwtToken(String authToken) {
        if (authToken == null || authToken.trim().isEmpty()) {
            logger.debug("JWT token is null or empty");
            return false;
        }
        try {
            Jwts.parser()
                    .verifyWith((SecretKey) key())
                    .build().parseSignedClaims(authToken);
            return true;
        } catch (MalformedJwtException e) {
            logger.debug("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            logger.debug("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            logger.debug("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.debug("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }
}
