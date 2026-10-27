package com.schoolmate.authentication.session.service;

import com.schoolmate.authentication.session.entity.RefreshTokenEntity;
import com.schoolmate.authentication.session.repository.RefreshTokenRepository;
import com.schoolmate.systemservices.shared.ApiException;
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
class SessionTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private SessionTokenService sessionTokenService;
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        sessionTokenService = new SessionTokenService(refreshTokenRepository, 30);
    }

    @Test
    void issue_revokesEveryOtherSessionForThatUser_beforeIssuingNewOne() {
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        sessionTokenService.issue(userId);

        InOrder order = inOrder(refreshTokenRepository);
        order.verify(refreshTokenRepository).revokeAllForUser(userId);
        order.verify(refreshTokenRepository).save(any());
    }

    @Test
    void validateAndConsume_rejectsAlreadyUsedToken() {
        RefreshTokenEntity used = new RefreshTokenEntity();
        used.setUserId(userId);
        used.setRevoked(true);
        used.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(used));

        assertThatThrownBy(() -> sessionTokenService.validateAndConsume("some-raw-token"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("please log in again");
    }

    @Test
    void validateAndConsume_rejectsExpiredToken() {
        RefreshTokenEntity expired = new RefreshTokenEntity();
        expired.setUserId(userId);
        expired.setRevoked(false);
        expired.setExpiresAt(Instant.now().minus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> sessionTokenService.validateAndConsume("some-raw-token"))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void validateAndConsume_revokesTokenOnUse_soItCannotBeReplayed() {
        RefreshTokenEntity valid = new RefreshTokenEntity();
        valid.setUserId(userId);
        valid.setRevoked(false);
        valid.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(valid));

        UUID resolvedUserId = sessionTokenService.validateAndConsume("some-raw-token");

        assertThat(resolvedUserId).isEqualTo(userId);

        ArgumentCaptor<RefreshTokenEntity> captor = ArgumentCaptor.forClass(RefreshTokenEntity.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(captor.getValue().isRevoked()).isTrue();
    }
}
