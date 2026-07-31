package com.grepl;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import groovy.lang.MissingPropertyException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A simple interactive Groovy REPL (Read-Eval-Print Loop).
 *
 * <p>Input is accumulated until brackets/quotes are balanced, so multi-line
 * constructs (blocks, closures, etc.) work before evaluation is attempted.
 */
public final class Repl {

    private static final String PROMPT = "grepl> ";
    private static final String CONTINUATION_PROMPT = "     > ";
    private static final String[] EXIT_COMMANDS = {":quit", ":q", ":exit"};

    /**
     * Matches "def name = ..." variable declarations so the leading "def"
     * can be stripped. Plain (un-def'd) assignments are stored by Groovy's
     * Binding and survive across evaluate() calls, whereas "def" locals do
     * not, so this lets variables persist across REPL turns like a user
     * would expect.
     */
    private static final Pattern DEF_DECLARATION =
            Pattern.compile("(?m)^(\\s*)def\\s+(\\w+)(\\s*=)");

    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));

        Binding binding = new Binding();
        GroovyShell shell = new GroovyShell(binding);

        System.out.println("gREPL - simple Groovy REPL (Java 17). Type :quit to exit.");

        StringBuilder buffer = new StringBuilder();

        while (true) {
            String prompt = buffer.length() == 0 ? PROMPT : CONTINUATION_PROMPT;
            System.out.print(prompt);
            System.out.flush();

            String line = reader.readLine();
            if (line == null) {
                break;
            }

            if (buffer.length() == 0 && isExitCommand(line)) {
                break;
            }

            buffer.append(line).append('\n');

            if (isIncomplete(buffer.toString())) {
                continue;
            }

            String source = buffer.toString();
            buffer.setLength(0);

            try {
                Object result = shell.evaluate(stripDef(source));
                if (result != null) {
                    System.out.println("=> " + result);
                }
            } catch (MissingPropertyException e) {
                System.out.println("error: unknown variable '" + e.getProperty() + "'");
            } catch (Exception e) {
                System.out.println("error: " + e);
            }
        }

        System.out.println("Bye!");
    }

    private static boolean isExitCommand(String line) {
        String trimmed = line.trim();
        for (String cmd : EXIT_COMMANDS) {
            if (cmd.equals(trimmed)) {
                return true;
            }
        }
        return false;
    }

    private static String stripDef(String source) {
        Matcher matcher = DEF_DECLARATION.matcher(source);
        return matcher.replaceAll("$1$2$3");
    }

    /**
     * Scans for unbalanced brackets or an unterminated string/comment,
     * treating the input as incomplete until everything closes. This is a
     * lightweight stand-in for a real parser and does not need to be
     * perfect - it just needs to keep the REPL waiting for more input
     * while the user is mid-block or mid-string.
     */
    private static boolean isIncomplete(String source) {
        int depth = 0;
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inTripleSingle = false;
        boolean inTripleDouble = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        int i = 0;
        int len = source.length();
        while (i < len) {
            char c = source.charAt(i);

            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                }
                i++;
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && i + 1 < len && source.charAt(i + 1) == '/') {
                    inBlockComment = false;
                    i += 2;
                    continue;
                }
                i++;
                continue;
            }
            if (inTripleSingle) {
                if (source.startsWith("'''", i)) {
                    inTripleSingle = false;
                    i += 3;
                    continue;
                }
                i++;
                continue;
            }
            if (inTripleDouble) {
                if (source.startsWith("\"\"\"", i)) {
                    inTripleDouble = false;
                    i += 3;
                    continue;
                }
                i++;
                continue;
            }
            if (inSingleQuote) {
                if (c == '\\') {
                    i += 2;
                    continue;
                }
                if (c == '\'') {
                    inSingleQuote = false;
                }
                i++;
                continue;
            }
            if (inDoubleQuote) {
                if (c == '\\') {
                    i += 2;
                    continue;
                }
                if (c == '"') {
                    inDoubleQuote = false;
                }
                i++;
                continue;
            }

            if (c == '/' && i + 1 < len && source.charAt(i + 1) == '/') {
                inLineComment = true;
                i += 2;
                continue;
            }
            if (c == '/' && i + 1 < len && source.charAt(i + 1) == '*') {
                inBlockComment = true;
                i += 2;
                continue;
            }
            if (source.startsWith("'''", i)) {
                inTripleSingle = true;
                i += 3;
                continue;
            }
            if (source.startsWith("\"\"\"", i)) {
                inTripleDouble = true;
                i += 3;
                continue;
            }
            if (c == '\'') {
                inSingleQuote = true;
                i++;
                continue;
            }
            if (c == '"') {
                inDoubleQuote = true;
                i++;
                continue;
            }
            if (c == '(' || c == '{' || c == '[') {
                depth++;
                i++;
                continue;
            }
            if (c == ')' || c == '}' || c == ']') {
                depth--;
                i++;
                continue;
            }
            i++;
        }

        return depth > 0 || inSingleQuote || inDoubleQuote || inTripleSingle
                || inTripleDouble || inBlockComment;
    }
}
