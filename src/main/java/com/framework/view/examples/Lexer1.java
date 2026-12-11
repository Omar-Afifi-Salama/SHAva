package com.framework.view;

public class Lexer1 {
    public static void main(String[] args) {
        String s = "{}\n:;.,\n$#==>==>\n++=-=//#()\n!=//\n*** /";
        System.out.println(s);
        Lexer l = new CLexer(s);
        LexList lst = l.lex();
        for (Token token : lst.tokens()) {
            System.out.println(token);
        }
    }
}
