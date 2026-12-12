package com.framework.view;

public class Lexer3 {
    public static void main(String[] args) {
        String s = "int x = 5; str y = '15'; double z = 25.0; bool a = true; void b; str c = 'a";
        System.out.println(s);
        Lexer l = new CLexer(s);
        LexList lst = l.lex();
        System.out.println("-----------------------");
        for (Token token : lst.tokens()) {
            System.out.println(token);
        }
        System.out.println("-----------------------");
        for (LexError error : lst.errors()) {
            System.out.println(error);
        }
    }
}
