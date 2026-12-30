package com.sprint.mopl.auth;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.sprint.mopl.auth.application.dto.ReissuedTokens;
import com.sprint.mopl.auth.application.dto.TokenPair;
import com.sprint.mopl.auth.application.port.out.AuthSessionRepository;
import com.sprint.mopl.auth.application.service.AuthService;
import com.sprint.mopl.auth.domain.AuthErrorCode;
import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.service.UserFacade;

/**
 * 인증 세션 동시성 테스트.
 * 요청마다 별도 트랜잭션으로 커밋해야 하므로 @Transactional 을 붙이지 않는다.
 */
@SpringBootTest
@Import(PostgresTestConfig.class)
class AuthConcurrencyTest {

    private static final int THREADS = 8;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserFacade userFacade;

    @MockitoSpyBean
    private AuthSessionRepository authSessionRepository;

    private ExecutorService executor;

    private UserDto user;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(THREADS);
        user = userFacade.signup(
            new UserCreateCommand("회원", UUID.randomUUID() + "@example.com", "password1"));
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    @DisplayName("두 재발급이 모두 세션 조회를 통과해도 한 건만 성공한다")
    void concurrentReissueSucceedsOnce() throws Exception {
        TokenPair tokens = authService.signIn(newSubject());

        // 두 요청이 모두 조회를 마친 뒤에야 갱신으로 넘어가게 한다
        CyclicBarrier bothRead = new CyclicBarrier(2);
        doAnswer(invocation -> {
            Object session = invocation.callRealMethod();
            bothRead.await(5, TimeUnit.SECONDS);
            return session;
        }).when(authSessionRepository).findByRefreshTokenHash(anyString());

        Callable<ReissuedTokens> reissue = () -> authService.reissueAccessToken(tokens.refreshToken());
        List<Future<ReissuedTokens>> results = executor.invokeAll(List.of(reissue, reissue));

        List<ReissuedTokens> succeeded = new ArrayList<>();
        List<Throwable> failed = new ArrayList<>();
        for (Future<ReissuedTokens> result : results) {
            try {
                succeeded.add(result.get());
            } catch (ExecutionException e) {
                failed.add(e.getCause());
            }
        }

        assertThat(succeeded).hasSize(1);
        assertThat(failed).singleElement().satisfies(this::assertInvalidRefreshToken);
    }

    @Test
    @DisplayName("재발급 도중 다시 로그인하면 늦게 끝나는 재발급은 새 세션을 덮어쓰지 못한다")
    void staleReissueDoesNotOverwriteNewSession() {
        TokenPair old = authService.signIn(newSubject());

        // 재발급이 세션을 읽은 직후에 재로그인을 커밋시킨다
        AtomicReference<TokenPair> latest = new AtomicReference<>();
        doAnswer(invocation -> {
            Object session = invocation.callRealMethod();
            latest.set(executor.submit(() -> authService.signIn(newSubject())).get(5, TimeUnit.SECONDS));
            return session;
        }).when(authSessionRepository).findByRefreshTokenHash(anyString());

        assertThatThrownBy(() -> authService.reissueAccessToken(old.refreshToken()))
            .satisfies(this::assertInvalidRefreshToken);

        reset(authSessionRepository);
        assertThat(authService.authenticate(old.accessToken())).isEmpty();
        assertThat(authService.authenticate(latest.get().accessToken())).isPresent();
        assertThatCode(() -> authService.reissueAccessToken(latest.get().refreshToken()))
            .doesNotThrowAnyException();
    }

    @RepeatedTest(10)
    @DisplayName("이전 토큰의 로그아웃과 재로그인이 겹쳐도 새 세션은 남는다")
    void signOutDoesNotDeleteNewSession() throws Exception {
        TokenPair old = authService.signIn(newSubject());

        List<Optional<TokenPair>> results = runTogether(List.of(
            () -> {
                authService.signOut(old.refreshToken());
                return Optional.empty();
            },
            () -> Optional.of(authService.signIn(newSubject()))
        ));

        TokenPair latest = results.get(1).orElseThrow();
        assertThat(authService.authenticate(latest.accessToken())).isPresent();
    }

    @Test
    @DisplayName("첫 로그인이 동시에 몰려도 모두 성공하고 세션은 하나만 남는다")
    void concurrentSignInKeepsOneSession() throws Exception {
        Callable<TokenPair> signIn = () -> authService.signIn(newSubject());

        List<TokenPair> results = runTogether(Collections.nCopies(THREADS, signIn));

        assertThat(results)
            .filteredOn(tokens -> authService.authenticate(tokens.accessToken()).isPresent())
            .hasSize(1);
    }

    // 모든 작업이 준비된 뒤 한꺼번에 출발시키고, 결과를 작업 순서대로 돌려준다
    private <T> List<T> runTogether(List<Callable<T>> tasks) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = tasks.stream()
            .map(task -> executor.submit(() -> {
                start.await();
                return task.call();
            }))
            .toList();
        start.countDown();

        List<T> results = new ArrayList<>();
        for (Future<T> future : futures) {
            results.add(future.get(10, TimeUnit.SECONDS));
        }
        return results;
    }

    private TokenSubject newSubject() {
        return new TokenSubject(user.email(), "USER", user.id(), UUID.randomUUID().toString());
    }

    private void assertInvalidRefreshToken(Throwable error) {
        assertThat(error)
            .isInstanceOfSatisfying(MoplException.class, e ->
                assertThat(e.getErrorCode()).isEqualTo(AuthErrorCode.INVALID_REFRESH_TOKEN));
    }
}
