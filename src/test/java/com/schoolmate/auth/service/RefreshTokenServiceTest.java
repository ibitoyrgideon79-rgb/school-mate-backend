package com.schoolmate.auth.service;

import com.schoolmate.auth.entity.RefreshToken;
import com.schoolmate.auth.repository.RefreshTokenRepository;
import com.schoolmate.common.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, 30);
    }

    @Test
    void issue_revokesEveryOtherSessionForThatUser_beforeIssuingNewOne() {
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        refreshTokenService.issue(userId);

        InOrder order = inOrder(refreshTokenRepository);
        order.verify(refreshTokenRepository).revokeAllForUser(userId);
        order.verify(refreshTokenRepository).save(any());
    }

    @Test
    void validateAndConsume_rejectsAlreadyUsedToken() {
        RefreshToken used = new RefreshToken();
        used.setUserId(userId);
        used.setRevoked(true);
        used.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(used));

        assertThatThrownBy(() -> refreshTokenService.validateAndConsume("some-raw-token"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("please log in again");
    }

    @Test
    void validateAndConsume_rejectsExpiredToken() {
        RefreshToken expired = new RefreshToken();
        expired.setUserId(userId);
        expired.setRevoked(false);
        expired.setExpiresAt(Instant.now().minus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> refreshTokenService.validateAndConsume("some-raw-token"))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void validateAndConsume_revokesTokenOnUse_soItCannotBeReplayed() {
        RefreshToken valid = new RefreshToken();
        valid.setUserId(userId);
        valid.setRevoked(false);
        valid.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(valid));

        UUID resolvedUserId = refreshTokenService.validateAndConsume("some-raw-token");

        assertThat(resolvedUserId).isEqualTo(userId);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(captor.getValue().isRevoked()).isTrue();
    }
}
