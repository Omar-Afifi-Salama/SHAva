package com.framework.view;

import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        for (String arg : args) {
            Transpiler t = Transpiler.fromFile(arg);
            t.write("out/" + arg.replace(".shava", ".html"));
        }
    }
}
