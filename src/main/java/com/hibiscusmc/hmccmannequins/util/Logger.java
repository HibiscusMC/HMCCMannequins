package com.hibiscusmc.hmccmannequins.util;

import lombok.extern.slf4j.Slf4j;

@Slf4j(topic = "HMCCMannequins")
public final class Logger {

    private Logger() {
    }

    public static void log(String message, Object... arguments) {
        log.info(message, arguments);
    }

    public static void warning(String message, Object... arguments) {
        log.warn(message, arguments);
    }

    public static void error(String message, Object... arguments) {
        log.error(message, arguments);
    }

    public static void error(String message, Throwable throwable) {
        log.error(message, throwable);
    }
}