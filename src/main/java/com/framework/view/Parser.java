package com.framework.view;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the AST from the token stream. Indentation (INDENT/DEDENT) creates
 * parent-child nesting; trailing tokens on the same line form a nesting chain
 * (`h1 span b ${name}` = h1 > span > b with the interpolation inside b).
 */
final class Parser {

    private final List<Token> tokens;
    private final ErrorList errors;
    private int pos = 0;

    private FrontMatter frontMatter;

    Parser(List<Token> tokens, ErrorList errors) {
        this.tokens = tokens;
        this.errors = errors;
    }

    Compilation parse() {
        skipNewlines(); // the lexer starts every content line with a NEWLINE token
        List<String> params = check(TokenType.LEFT_PAREN) ? parseParams() : null;
        List<Node> body = parseBlock(false);

        return new Compilation(frontMatter, params, body, errors);
    }

    // --- Statements ---

    private List<Node> parseBlock(boolean stopAtDedent) {
        List<Node> nodes = new ArrayList<>();

        while (true) {
            if (check(TokenType.EOF)) {
                if (stopAtDedent) error("Unexpected end of file: unclosed block");
                break;
            }
            if (check(TokenType.DEDENT)) {
                next();
                break;
            }
            if (check(TokenType.INDENT)) {
                next();
                error("Unexpected indentation");
                continue;
            }
            skipNewlines();
            if (check(TokenType.DEDENT) || check(TokenType.EOF)) continue;

            nodes.add(parseNode());
        }

        return nodes;
    }

    /** One line = one statement: front matter, control flow, element chain, or text. */
    private Node parseNode() {
        return switch (peek().type()) {
            case FRONT_MATTER -> parseFrontMatter();
            case IF -> parseIf();
            case FOR -> parseFor();
            case IDENTIFIER -> parseCallLine();
            case STRING -> {
                Token t = next();
                yield new TextNode(t.literal());
            }
            case DOLLAR_BRACE -> {
                next();
                yield parseInterpolation();
            }
            default -> {
                error("Unexpected token: " + peek().type());
                next();
                yield new TextNode("");
            }
        };
    }

    private Node parseFrontMatter() {
        Token raw = next();
        if (frontMatter != null) {
            errors.add(raw.line(), raw.col(), "Duplicate front matter block");
        }
        FrontMatter parsed = FrontMatter.parse(raw.literal(), errors);

        if (frontMatter == null) frontMatter = parsed;
        return new TextNode(""); // front matter is page config, not body content
    }

    private Node parseIf() {
        next(); // 'if'
        List<String> condition = parsePath();
        List<Node> thenBody = parseIndentedBlockOrEmpty();
        List<Node> elseBody = List.of();

        if (check(TokenType.ELSE)) {
            next();
            if (check(TokenType.IF)) {
                elseBody = List.of(parseIf());
            } else {
                elseBody = parseIndentedBlockOrEmpty();
            }
        }

        return new IfNode(condition, thenBody, elseBody);
    }

    private Node parseFor() {
        next(); // 'for'
        String varName = expectIdentifier("loop variable");
        expect(TokenType.IN, "'in' between loop variable and list");
        List<String> source = parsePath();
        List<Node> body = parseIndentedBlockOrEmpty();

        return new ForNode(varName, source, body);
    }

    // --- Elements and components ---

    /** Element line: `tag(key: value ...) chain...` possibly followed by an indented block. */
    private Node parseCallLine() {
        Token name = next();

        if (isComponentName(name.literal())) {
            return parseComponentCall(name);
        }

        ElementNode element = new ElementNode(name.literal(), parseAttrs(), new ArrayList<>());
        parseSameLineInto(element);

        // children by indentation
        if (skipNewlines() && check(TokenType.INDENT)) {
            next();
            element.children().addAll(parseBlock(true));
        }

        return element;
    }

    /** Trailing tokens on the same line nest left-to-right into the deepest element. */
    private void parseSameLineInto(ElementNode top) {
        ElementNode deepest = top;

        while (true) {
            if (check(TokenType.STRING)) {
                deepest.children().add(new TextNode(next().literal()));
            } else if (check(TokenType.DOLLAR_BRACE)) {
                next();
                deepest.children().add(parseInterpolation());
            } else if (check(TokenType.IDENTIFIER)) {
                Token name = next();

                if (isComponentName(name.literal())) {
                    deepest.children().add(parseComponentCall(name)); // component: chain ends here
                } else {
                    ElementNode child = new ElementNode(name.literal(), parseAttrs(), new ArrayList<>());
                    deepest.children().add(child);
                    deepest = child;
                }
            } else {
                break;
            }
        }
    }

    /** `NoteCard(note)` — a capitalized name is a component file lookup. */
    private Node parseComponentCall(Token name) {
        // "Note Card(note)" is always a mistake: spaces are not allowed in component names
        if (check(TokenType.IDENTIFIER)) {
            Token extra = next();
            errors.add(extra.line(), extra.col(),
                "Invalid component name: '" + name.literal() + " " + extra.literal()
                    + "' has spaces (components are one Capitalized word)");
        }

        expect(TokenType.LEFT_PAREN, "'(' after component name");
        List<List<String>> args = new ArrayList<>();

        if (!check(TokenType.RIGHT_PAREN)) {
            args.add(parsePath());
            while (check(TokenType.COMMA)) {
                next();
                args.add(parsePath());
            }
        }
        expect(TokenType.RIGHT_PAREN, "')' to close component arguments");

        return new ComponentNode(name.literal(), args);
    }

    private List<Attr> parseAttrs() {
        List<Attr> attrs = new ArrayList<>();
        if (!check(TokenType.LEFT_PAREN)) return attrs;

        next();
        while (!check(TokenType.RIGHT_PAREN) && !check(TokenType.EOF)) {
            String attrName = expectIdentifier("attribute name");
            expect(TokenType.COLON, "':' after attribute name");

            if (check(TokenType.STRING)) {
                attrs.add(Attr.ofLiteral(attrName, next().literal()));
            } else if (check(TokenType.INT) || check(TokenType.DOUBLE)) {
                attrs.add(Attr.ofLiteral(attrName, next().literal()));
            } else if (check(TokenType.IDENTIFIER)) {
                attrs.add(Attr.ofPath(attrName, parsePath()));
            } else {
                error("Expected attribute value (string, number, or path)");
                next(); // recover: skip the bad token
            }

            if (check(TokenType.COMMA)) next(); // separators are optional
        }
        expect(TokenType.RIGHT_PAREN, "')' to close attributes");

        return attrs;
    }

    // --- Shared pieces ---

    /** After a statement: INDENT block, or nothing (e.g. `if x` / `else` on one line). */
    private List<Node> parseIndentedBlockOrEmpty() {
        skipNewlines();
        if (check(TokenType.INDENT)) {
            next();
            return parseBlock(true);
        }
        return List.of();
    }

    /** user.name — one identifier, then `.identifier` repeatedly. */
    private List<String> parsePath() {
        List<String> path = new ArrayList<>();
        path.add(expectIdentifier("name"));
        while (check(TokenType.DOT)) {
            next();
            path.add(expectIdentifier("property after '.'"));
        }
        return path;
    }

    /** Parses `${path}` assuming the DOLLAR_BRACE token was already consumed. */
    private InterpNode parseInterpolation() {
        List<String> path = parsePath();
        expect(TokenType.RIGHT_BRACE, "'}' to close ${...}");
        return new InterpNode(path);
    }

    private List<String> parseParams() {
        next(); // '('
        List<String> params = new ArrayList<>();

        if (!check(TokenType.RIGHT_PAREN)) {
            params.add(expectIdentifier("component parameter"));
            while (check(TokenType.COMMA)) {
                next();
                params.add(expectIdentifier("component parameter"));
            }
        }
        expect(TokenType.RIGHT_PAREN, "')' to close the parameter list");

        return params;
    }

    // --- Token helpers ---

    private boolean isComponentName(String name) {
        return !name.isEmpty() && Character.isUpperCase(name.charAt(0));
    }

    private Token peek() {
        return tokens.get(Math.min(pos, tokens.size() - 1));
    }

    private Token next() {
        Token token = peek();
        if (pos < tokens.size() - 1) pos++;
        return token;
    }

    private boolean check(TokenType type) {
        return peek().type() == type;
    }

    /** Skips NEWLINE tokens; returns true if any were skipped. */
    private boolean skipNewlines() {
        boolean skipped = false;
        while (check(TokenType.NEWLINE)) {
            next();
            skipped = true;
        }
        return skipped;
    }

    private String expectIdentifier(String what) {
        if (check(TokenType.IDENTIFIER)) return next().literal();
        error("Expected " + what + " but found " + peek().type());
        return "";
    }

    private void expect(TokenType type, String context) {
        if (check(type)) {
            next();
            return;
        }
        error("Expected " + type + " " + context + " but found " + peek().type());
    }

    private void error(String message) {
        Token token = peek();
        errors.add(token.line(), token.col(), message);
    }
}
