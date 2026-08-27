package com.smitg.translateapp.core;

/** Recoverable translation failure. Must never crash the overlay process. */
public final class TranslateException extends Exception {
    public TranslateException(String message) {
        super(message);
    }

    public TranslateException(String message, Throwable cause) {
        super(message, cause);
    }
}
