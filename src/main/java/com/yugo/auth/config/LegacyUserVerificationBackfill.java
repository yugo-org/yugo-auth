package com.yugo.auth.config;

import com.yugo.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class LegacyUserVerificationBackfill implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!hasColumn("verification_status") || !hasColumn("phone_verified")
                || !hasColumn("email_verified") || !hasColumn("kyc_status")) {
            return;
        }

        int updated = userRepository.backfillLegacyVerificationColumns();
        if (updated > 0) {
            log.info("Backfilled {} users from legacy verification_status into phone/email/KYC fields", updated);
        }
    }

    private boolean hasColumn(String columnName) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = current_schema()
                  AND table_name = 'users'
                  AND column_name = ?
                """,
                Integer.class,
                columnName
        );
        return count != null && count > 0;
    }
}
