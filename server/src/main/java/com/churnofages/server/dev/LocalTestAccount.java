package com.churnofages.server.dev;

import com.sanathupadhya.auth.AccountRegistry;
import com.sanathupadhya.auth.NewAccount;
import com.sanathupadhya.webbasics.ConflictException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Local development only: creates a ready-made test account on start, so a developer can sign in
 * without going through sign-up and the emailed code. Runs only with the "local" profile, which
 * {@code mvn spring-boot:run} turns on and the packaged jar never does. The username and password
 * are in application-local.yml, so they are public: never turn this on for a real server.
 */
@Component
@Profile("local")
class LocalTestAccount implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LocalTestAccount.class);

    private final AccountRegistry accounts;
    private final PasswordEncoder passwords;
    private final String username;
    private final String email;
    private final String password;

    LocalTestAccount(AccountRegistry accounts, PasswordEncoder passwords,
                     @Value("${churn.local.test-account.username}") String username,
                     @Value("${churn.local.test-account.email}") String email,
                     @Value("${churn.local.test-account.password}") String password) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            accounts.create(new NewAccount(username, email, passwords.encode(password), Map.of()));
            log.info("Local test account created. Sign in as '{}' with password '{}'.", username, password);
        } catch (ConflictException alreadyThere) {
            log.info("Local test account ready. Sign in as '{}' with password '{}'.", username, password);
        }
    }
}
