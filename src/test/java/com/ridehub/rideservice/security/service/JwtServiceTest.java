package com.ridehub.rideservice.security.service;

import com.ridehub.rideservice.security.jwt.JwtProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Nested;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    @Mock
    private JwtProperties jwtProperties;

    @InjectMocks
    private JwtService jwtService;

    private String secret;

    private String token;

    private UserDetails userDetails;

    @BeforeEach
    void setUp() {

        secret =
                "my-super-secure-secret-key-for-jwt-testing-123456789";

        when(jwtProperties.getSecret())
                .thenReturn(secret);

        token = createToken(
                "sahasra",
                1L,
                "USER"
        );

        userDetails =
                User.builder()
                        .username("sahasra")
                        .password("password")
                        .authorities("ROLE_USER")
                        .build();
    }

    private String createToken(
            String username,
            Long userId,
            String role) {

        return io.jsonwebtoken.Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(
                        new Date(
                                System.currentTimeMillis()
                                        + 60 * 60 * 1000
                        )
                )
                .signWith(
                        io.jsonwebtoken.security.Keys.hmacShaKeyFor(
                                secret.getBytes(
                                        java.nio.charset.StandardCharsets.UTF_8
                                )
                        )
                )
                .compact();
    }

    @Nested
    @DisplayName("Username Extraction Tests")
    class UsernameExtractionTests {

        @Test
        @DisplayName("should extract username from token")
        void shouldExtractUsername() {

            String username =
                    jwtService.extractUsername(token);

            assertEquals(
                    "sahasra",
                    username
            );
        }

        @Test
        @DisplayName("should return subject as username")
        void shouldReturnSubjectAsUsername() {

            String username =
                    jwtService.extractClaim(
                            token,
                            Claims::getSubject
                    );

            assertEquals(
                    "sahasra",
                    username
            );
        }
    }

    @Nested
    @DisplayName("Role Extraction Tests")
    class RoleExtractionTests {

        @Test
        @DisplayName("should extract role from token")
        void shouldExtractRole() {

            String role =
                    jwtService.extractRole(token);

            assertEquals(
                    "USER",
                    role
            );
        }

        @Test
        @DisplayName("should extract different role correctly")
        void shouldExtractDifferentRole() {

            String adminToken =
                    createToken(
                            "admin",
                            10L,
                            "ADMIN"
                    );

            assertEquals(
                    "ADMIN",
                    jwtService.extractRole(adminToken)
            );
        }
    }

    @Nested
    @DisplayName("User ID Extraction Tests")
    class UserIdExtractionTests {

        @Test
        @DisplayName("should extract user id from token")
        void shouldExtractUserId() {

            Long userId =
                    jwtService.extractUserId(token);

            assertEquals(
                    1L,
                    userId
            );
        }

        @Test
        @DisplayName("should extract different user id correctly")
        void shouldExtractDifferentUserId() {

            String anotherToken =
                    createToken(
                            "john",
                            99L,
                            "DRIVER"
                    );

            assertEquals(
                    99L,
                    jwtService.extractUserId(anotherToken)
            );
        }
    }

    @Nested
    @DisplayName("Expiration Tests")
    class ExpirationTests {

        @Test
        @DisplayName("should extract expiration date")
        void shouldExtractExpiration() {

            Date expiration =
                    jwtService.extractExpiration(token);

            assertNotNull(expiration);

            assertTrue(
                    expiration.after(new Date())
            );
        }
    }

    @Nested
    @DisplayName("Claims Extraction Tests")
    class ClaimsExtractionTests {

        @Test
        @DisplayName("should extract all claims")
        void shouldExtractAllClaims() {

            Claims claims =
                    jwtService.extractAllClaims(token);

            assertNotNull(claims);

            assertEquals(
                    "sahasra",
                    claims.getSubject()
            );

            assertEquals(
                    "USER",
                    claims.get("role", String.class)
            );

            assertEquals(
                    1L,
                    claims.get("userId", Long.class)
            );
        }
    }

    @Nested
    @DisplayName("Token Validation Tests")
    class TokenValidationTests {

        @Test
        @DisplayName("should return true for valid token and matching user")
        void shouldReturnTrueForValidToken() {

            boolean result =
                    jwtService.isTokenValid(
                            token,
                            userDetails
                    );

            assertTrue(result);
        }


        @Test
        @DisplayName("should return false when username does not match")
        void shouldReturnFalseWhenUsernameDoesNotMatch() {

            UserDetails anotherUser =
                    User.builder()
                            .username("john")
                            .password("password")
                            .authorities("ROLE_USER")
                            .build();

            boolean result =
                    jwtService.isTokenValid(
                            token,
                            anotherUser
                    );

            assertFalse(result);
        }

        @Test
        @DisplayName("should return false for expired token")
        void shouldReturnFalseForExpiredToken() {

            String expiredToken =
                    io.jsonwebtoken.Jwts.builder()
                            .subject("sahasra")
                            .claim("userId", 1L)
                            .claim("role", "USER")
                            .issuedAt(
                                    new Date(
                                            System.currentTimeMillis()
                                                    - 7200000
                                    )
                            )
                            .expiration(
                                    new Date(
                                            System.currentTimeMillis()
                                                    - 3600000
                                    )
                            )
                            .signWith(
                                    io.jsonwebtoken.security.Keys
                                            .hmacShaKeyFor(
                                                    secret.getBytes(
                                                            java.nio.charset.StandardCharsets.UTF_8
                                                    )
                                            )
                            )
                            .compact();

            assertThrows(
                    io.jsonwebtoken.ExpiredJwtException.class,
                    () -> jwtService.isTokenValid(
                            expiredToken,
                            userDetails
                    )
            );
        }

        @Test
        @DisplayName("should reject token signed with different secret")
        void shouldRejectTokenWithDifferentSecret() {

            String invalidToken =
                    io.jsonwebtoken.Jwts.builder()
                            .subject("sahasra")
                            .claim("userId", 1L)
                            .claim("role", "USER")
                            .expiration(
                                    new Date(
                                            System.currentTimeMillis()
                                                    + 3600000
                                    )
                            )
                            .signWith(
                                    io.jsonwebtoken.security.Keys
                                            .hmacShaKeyFor(
                                                    "different-secret-key-for-testing-123456789"
                                                            .getBytes(
                                                                    java.nio.charset.StandardCharsets.UTF_8
                                                            )
                                            )
                            )
                            .compact();

            assertThrows(
                    io.jsonwebtoken.security.SignatureException.class,
                    () -> jwtService.extractAllClaims(invalidToken)
            );
        }
    }
}