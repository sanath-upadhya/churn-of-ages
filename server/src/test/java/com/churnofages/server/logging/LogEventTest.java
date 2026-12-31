package com.churnofages.server.logging;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LogEventTest {

    /** Alerts are written from docs/logging.md, so it must name every event at its real level. */
    @Test
    void theDocsListEveryEventWithItsLevel() throws IOException {
        String docs = Files.readString(Path.of("../docs/logging.md"));
        for (LogEvent event : LogEvent.values()) {
            assertThat(docs).contains("| `" + event.id() + "` | " + event.level() + " |");
        }
    }

    @Test
    void textFromOutsideIsOneShortLine() {
        assertThat(LogContext.clean("a\r\nFAKE LINE\u0000b", 100)).isEqualTo("a FAKE LINE b");
        assertThat(LogContext.clean("abcdef", 3)).isEqualTo("abc");
        assertThat(LogContext.clean(null, 3)).isEmpty();
    }
}
