# gREPL

A simple interactive Groovy REPL (Read-Eval-Print Loop) built on Java 17.

Input is accumulated until brackets/quotes are balanced, so multi-line
constructs (blocks, closures, etc.) work before evaluation is attempted.
Type `:quit`, `:q`, or `:exit` to leave the REPL.

## Building

```
mvn package
```

This produces a thin jar at `target/grepl.jar` — it does **not** bundle
dependencies (Groovy), so it can't be run with `java -jar` on its own. Use
one of the options below instead.

## Running by hand

### Option 1: `mvn exec:java`

No plugin needs to be pre-declared in the pom; Maven resolves the plugin
by its full coordinates on the command line:

```
mvn compile org.codehaus.mojo:exec-maven-plugin:3.1.0:java \
  -Dexec.mainClass=com.grepl.Repl -Dexec.classpathScope=compile
```

### Option 2: plain `java` with a built classpath

```
mvn dependency:build-classpath -Dmdep.outputFile=cp.txt
java -cp "target/classes:$(cat cp.txt)" com.grepl.Repl
```

## Notes

- Input is read via plain `java.io` (`BufferedReader` over `System.in`),
  not a line-editing library, so there's no history or arrow-key recall —
  Ctrl+C simply kills the JVM like any normal Java program.
