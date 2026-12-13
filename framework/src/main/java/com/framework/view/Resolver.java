package com.framework.view;

import java.util.Objects;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

final class Resolver {
    private final List<Stmt> stmts;
    private final StringBuilder html = new StringBuilder("<!DOCTYPE html>\n<html lang=\"en\">");
    private final Map<String, Object> variables = new HashMap<>();
    private final Map<String, FunctionDeclaration> functions = new HashMap<>();
    private int depth = 0;

    Resolver(List<Stmt> stmts) {
        this.stmts = stmts;
    }

    /** Initial global variables seeded from the host (Java) side, e.g. model data. */
    Resolver(List<Stmt> stmts, Map<String, Object> globals) {
        this.stmts = stmts;
        if (globals != null) {
            variables.putAll(globals);
        }
    }

    // carries a return or yield up the stack
    private static final class Signal extends RuntimeException {
        final boolean isYield;
        final Object value;

        Signal(boolean isYield, Object value) {
            super(null, null, false, false);
            this.isYield = isYield;
            this.value = value;
        }
    }

    private Object castToVarType(VarType type, Object value) {
        if (type == VarType.VOID) {
            if (value != null) {
                throw new RuntimeException("Void function cannot return a value");
            }
            return null;
        }
        if (value == null) {
            throw new NullPointerException("Value cannot be null for type " + type);
        }
        return switch (type) {
            case STRING -> (String) value;
            case INT -> (Integer) value;
            case DOUBLE -> (Double) value;
            case BOOL -> (Boolean) value;
            case VOID -> null;
        };
    }

    private Object eval(Expr expr) {
        return switch (expr) {
            case Literal literal -> literal.val();
            case Variable variable -> Objects.requireNonNull(variables.get(variable.name()), "Undefined variable " + variable.name());
            case Unary u -> unary(u);
            case Binary b -> binary(b);
            case Cast c -> cast(eval(c.val()), c.target());
            case Call c -> callFunction(c);
        };
    }

    private Object unary(Unary u) {
        Object value = eval(u.right());

        if (u.operation() == TokenType.NOT) {
            return !(Boolean) value;
        }

        if (value instanceof Integer i) {
            return -i;
        }

        return -(Double) value;
    }

    @SuppressWarnings("unchecked")
    private Object binary(Binary b) {
        TokenType op = b.operation();
        Object l = eval(b.left());
        Object r;

        if (op == TokenType.PLUS && l instanceof String) {
            r = eval(b.right()); // string concat accepts any type: 'a' + 1 -> 'a1'
        } else {
            r = l.getClass().cast(eval(b.right())); // no mixed types
        }

        return switch (op) {
            case AND -> (Boolean) l & (Boolean) r;
            case OR -> (Boolean) l | (Boolean) r;
            case AND_AND -> (Boolean) l && (Boolean) r;
            case OR_OR -> (Boolean) l || (Boolean) r;
            case EQUAL_EQUAL -> l.equals(r);
            case NOT_EQUAL -> !l.equals(r);
            case GREATER -> ((Comparable<Object>) l).compareTo(r) > 0;
            case GREATER_EQUAL -> ((Comparable<Object>) l).compareTo(r) >= 0;
            case LESS -> ((Comparable<Object>) l).compareTo(r) < 0;
            case LESS_EQUAL -> ((Comparable<Object>) l).compareTo(r) <= 0;
            default -> arithmetic(l, op, r);
        };
    }

    private Object arithmetic(Object l, TokenType op, Object r) {
        if (op == TokenType.PLUS && l instanceof String s) {
            return s + r;
        }

        if (l instanceof Integer a) {
            int c = (Integer) r;

            return switch (op) {
                case PLUS -> a + c;
                case MINUS -> a - c;
                case STAR -> a * c;
                case SLASH -> a / c;
                default -> throw new RuntimeException("Cannot apply " + op + " to int");
            };
        }

        if (l instanceof Double a) {
            double c = (Double) r;
            return switch (op) {
                case PLUS -> a + c;
                case MINUS -> a - c;
                case STAR -> a * c;
                case SLASH -> a / c;
                case STAR_STAR -> Math.pow(a, c);
                default -> throw new RuntimeException("Cannot apply " + op + " to double");
            };
        }

        throw new RuntimeException("Cannot apply " + op + " to " + l.getClass().getSimpleName());
    }

    // the Java casts reject every other source type
    private Object cast(Object obj, VarType target) {
        return switch (target) {
            case STRING -> obj.toString();
            case INT -> ((Double) obj).intValue();
            case DOUBLE -> ((Integer) obj).doubleValue();
            default -> throw new RuntimeException("Cannot cast to " + target);
        };
    }

    private Object callFunction(Call c) {
        FunctionDeclaration function = functions.get(c.name());

        if (function == null) {
            throw new RuntimeException("Undefined function: " + c.name());
        }

        List<Parameter> params = function.parameters();
        List<Object> args = new ArrayList<>(c.args().size());

        for (Expr arg : c.args()) {
            args.add(eval(arg));
        }

        if (args.size() != params.size()) {
            throw new RuntimeException("Expected " + params.size() + " arguments for " + c.name() + ", got " + args.size());
        }

        Map<String, Object> saved = new HashMap<>(variables);
        for (int i = 0; i < args.size(); i++) {
            variables.put(params.get(i).name(), castToVarType(params.get(i).type(), args.get(i)));
        }

        Object value = null;
        try {
            execute(function.body());
        } catch (Signal s) {
            if (s.isYield) {
                throw s; // yield belongs to the enclosing block tag, not the function
            }
            value = s.value;
        }

        for (Parameter p : params) {
            variables.put(p.name(), saved.get(p.name()));
        }
        return castToVarType(function.returnType(), value);
    }

    private String escape(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private void openTag(String name, List<TagAttribute> attributes) {
        StringBuilder tag = new StringBuilder("\n").append(String.valueOf("  ").repeat(depth)).append('<').append(name);
        for (TagAttribute attr : attributes) {
            String value = (String) eval(attr.val());
            tag.append(' ').append(attr.name()).append("=\"").append(escape(value)).append('"');
        }
        html.append(tag).append('>');
    }

    private void emitBlockTag(BlockTag tag) {
        openTag(tag.name(), tag.attributes());
        depth++;
        try {
            execute(tag.body());
        } catch (Signal s) {
            if (!s.isYield) {
                throw s;
            }
            html.append("\n" + String.valueOf("  ").repeat(depth) + escape((String) s.value));
        } finally {
            depth--;
            html.append("\n" + String.valueOf("  ").repeat(depth));
            html.append("</").append(tag.name()).append('>');
        }
    }

    private void execute(Stmt stmt) {
        switch (stmt) {
            case Declaration declaration -> variables.put(declaration.name(), castToVarType(declaration.type(), eval(declaration.val())));
            case Assignment assignment -> variables.put(assignment.name(), variables.get(assignment.name()).getClass().cast(eval(assignment.val())));
            case FunctionDeclaration functionDeclaration -> functions.put(functionDeclaration.name(), functionDeclaration);

            case Call call -> callFunction(call);

            case Block block -> {
                for (Stmt blockStmt : block.stmts()) {
                    execute(blockStmt);
                }
            }

            case If ifStmt -> {
                if ((Boolean) eval(ifStmt.cond())) {
                    execute(ifStmt.thenBranch());
                } else if (ifStmt.elseBranch() != null) {
                    execute(ifStmt.elseBranch());
                }
            }

            case While whileStmt -> {
                while ((Boolean) eval(whileStmt.cond())) {
                    execute(whileStmt.body());
                }
            }

            case Return returnStmt -> throw new Signal(false, returnStmt.val() == null ? null : eval(returnStmt.val()));
            case Yield yieldStmt -> throw new Signal(true, eval(yieldStmt.val()));

            case VoidTag tag -> {
                openTag(tag.name(), tag.attributes());
            }

            case BlockTag tag -> emitBlockTag(tag);
        }
    }

    String resolve() {
        try {
            for (Stmt stmt : stmts) {
                execute(stmt);
            }
        } catch (Signal s) {
            throw new RuntimeException("yield outside of a tag block", s);
        }
        html.append("\n</html>");
        return html.toString();
    }
}
