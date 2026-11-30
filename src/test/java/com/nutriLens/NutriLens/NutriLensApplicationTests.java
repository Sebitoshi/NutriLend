package com.nutriLens.NutriLens;

import com.nutriLens.NutriLens.application.exception.InvalidCredential;
import com.nutriLens.NutriLens.domain.model.ChatMessage;
import com.nutriLens.NutriLens.domain.model.ChatRole;
import com.nutriLens.NutriLens.domain.model.User;
import com.nutriLens.NutriLens.domain.port.in.auth.AuthenticateTokenUseCase;
import com.nutriLens.NutriLens.domain.port.out.ChatRepository;
import com.nutriLens.NutriLens.domain.port.out.TokenProvider;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.document.ChatMessageDocument;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.repository.MongoChatMessageRepository;
import com.nutriLens.NutriLens.infrastructure.security.GoogleIdTokenValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class NutriLensApplicationTests {

    @Autowired
    private AuthenticateTokenUseCase authenticateToken;

    @Autowired
    private TokenProvider tokenProvider;

    @Autowired
    private ChatRepository chatRepository;

    @Autowired
    private MongoChatMessageRepository mongoMessages;

    @Test
    void contextLoads() {
    }

    @Test
    void authenticatesWithAnAccessToken() {
        User user = testUser();
        var session = authenticateToken.execute(tokenProvider.generateAccessToken(user));

        assertThat(session.getUserId()).isEqualTo(user.getId());
        assertThat(session.getEmail()).isEqualTo(user.getEmail());
    }

    @Test
    void refreshTokenCannotAuthenticateAnApiRequest() {
        String refreshToken = tokenProvider.generateRefreshToken(testUser());

        assertThatThrownBy(() -> authenticateToken.execute(refreshToken))
                .isInstanceOf(InvalidCredential.class);
    }

    @Test
    void rejectsMalformedGoogleIdToken() {
        var verifier = new GoogleIdTokenValidator("local-test.apps.googleusercontent.com");

        assertThatThrownBy(() -> verifier.verify("invalid-google-token"))
                .isInstanceOf(InvalidCredential.class);
    }

    @Test
    void recentChatContextContainsOnlyMessagesForTheUser() {
        String conversationId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        var firstMessage = new ChatMessageDocument(UUID.randomUUID().toString(), conversationId,
                17L, ChatRole.USER, "First account", now.minusSeconds(1));
        var secondMessage = new ChatMessageDocument(UUID.randomUUID().toString(), conversationId,
                23L, ChatRole.USER, "Second account", now);
        var messages = List.of(firstMessage, secondMessage);

        try {
            mongoMessages.saveAll(messages);
            assertThat(chatRepository.findRecent(conversationId, 17L, 1))
                    .extracting(ChatMessage::getContent)
                    .containsExactly(firstMessage.getContent());
        } finally {
            mongoMessages.deleteAll(messages);
        }
    }

    private User testUser() {
        User user = new User();
        user.setId(1L);
        user.setEmail("tester@example.invalid");
        return user;
    }
}
