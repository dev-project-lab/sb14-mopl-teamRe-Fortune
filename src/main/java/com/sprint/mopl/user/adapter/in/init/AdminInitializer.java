package com.sprint.mopl.user.adapter.in.init;

import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserRole;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final AdminProperties adminProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(@NonNull ApplicationArguments args) throws Exception {

        if (!userRepository.existsByEmail(adminProperties.email())) {
            User admin = User.create(
                "관리자", adminProperties.email(),
                passwordEncoder.encode(adminProperties.password()),
                UserRole.ADMIN
            );
            userRepository.save(admin);
            log.info("[Init] 관리자 계정 생성 완료");
        } else {
            log.info("[Init] 관리자 계정이 이미 존재하여 생성을 건너뜁니다.");
        }
    }
}
