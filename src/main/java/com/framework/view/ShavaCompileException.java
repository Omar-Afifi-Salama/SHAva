package com.framework.view;

/** Thrown when a .shava file fails to compile; carries the full error report. */
public class ShavaCompileException extends RuntimeException {

    public final String report;

    public ShavaCompileException(String report) {
        super(report);
        this.report = report;
    }
}
