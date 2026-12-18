package com.churnofages.server.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on scheduled jobs, so auth-starter deletes expired sign-up and reset codes every so
 * often ({@code auth.codes.keep-expired-for}).
 */
@Configuration
@EnableScheduling
public class AuthHousekeeping {
}
