// Copyright 2026 Petri Koistinen
// SPDX-License-Identifier: Apache-2.0

import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.IOException;
import java.net.URI;
import java.util.*;
import javax.lang.model.element.Modifier;
import javax.tools.*;

/** Parse stored sources without compiling them or running annotation processors. */
class CheckNumbers extends TreePathScanner<Void, Void> {
  private static final int EXPECTED_FIXTURE_FINDINGS = 4;
  private final Trees trees;
  private final List<String> findings = new ArrayList<>();

  private CheckNumbers(JavacTask task) {
    trees = Trees.instance(task);
  }

  private boolean namedValue() {
    for (TreePath path = getCurrentPath().getParentPath(); path != null; path = path.getParentPath()) {
      if (path.getLeaf() instanceof VariableTree variable) {
        return variable.getModifiers().getFlags().containsAll(Set.of(Modifier.STATIC, Modifier.FINAL))
            && variable.getName().toString().matches("[A-Z][A-Z0-9_]*")
            && !variable.getName().toString().matches("(VALUE|NUMBER|MAGIC|CONST|NUM)(_?[0-9]+)?");
      }
      switch (path.getLeaf().getKind()) {
        case METHOD_INVOCATION -> {
          var call = (MethodInvocationTree) path.getLeaf();
          if (!call.getMethodSelect().toString().matches("Duration[.]of(Seconds|Millis|Nanos)")
              || call.getArguments().size() != 1) return false;
        }
        case PARENTHESIZED, UNARY_MINUS, TYPE_CAST -> {}
        default -> { return false; }
      }
    }
    return false;
  }

  @Override
  public Void visitLiteral(LiteralTree literal, Void unused) {
    if (literal.getValue() instanceof Number value
        && value.doubleValue() != 0 && Math.abs(value.doubleValue()) != 1 && !namedValue()) {
      CompilationUnitTree unit = getCurrentPath().getCompilationUnit();
      long pos = trees.getSourcePositions().getStartPosition(unit, literal);
      findings.add(unit.getSourceFile().getName() + ":" + unit.getLineMap().getLineNumber(pos)
          + ": derive the value or define a documented domain constant for " + literal);
    }
    return null;
  }

  private static JavaFileObject source(String path, String content) throws Exception {
    return new SimpleJavaFileObject(new URI("mem", null, "/" + path, null), JavaFileObject.Kind.SOURCE) {
      public CharSequence getCharContent(boolean ignoreEncodingErrors) {
        return content;
      }
    };
  }

  private static List<String> check(List<JavaFileObject> sources) throws IOException {
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    try (var manager = compiler.getStandardFileManager(null, null, null)) {
      var errors = new DiagnosticCollector<JavaFileObject>();
      var task = (JavacTask) compiler.getTask(null, manager, errors, List.of("-proc:none"), null, sources);
      var scanner = new CheckNumbers(task);
      for (var unit : task.parse()) {
        scanner.scan(unit, null);
      }
      if (errors.getDiagnostics().stream().anyMatch(d -> d.getKind() == Diagnostic.Kind.ERROR)) {
        throw new IOException("Java parse error: " + errors.getDiagnostics());
      }
      return scanner.findings;
    }
  }

  private static String git(String... args) throws Exception {
    var command = new ArrayList<>(List.of("git"));
    Collections.addAll(command, args);
    var process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.INHERIT).start();
    String result = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
    if (process.waitFor() != 0) throw new IOException("Git snapshot unavailable");
    return result;
  }

  public static void main(String[] args) throws Exception {
    var fixture = source("a # %? /Example.java", """
        class Example {
          static final int PORT = 443;
          static final Duration REQUEST_TIME = Duration.ofSeconds(30);
          static final Object CLIENT = new Client(waitFor(20));
          static final int VALUE = 17;
          String text = "42"; // 20
          double raw() { return ok() ? 0xBB : 2.5; }
        }
        """);
    if (check(List.of(fixture)).size() != EXPECTED_FIXTURE_FINDINGS) throw new AssertionError("Java numeric check failed");
    for (String tree : args) {
      var sources = new ArrayList<JavaFileObject>();
      for (String path : git("ls-tree", "-rz", "--name-only", tree, "--", "src", "tools").split("\0")) {
        if (path.endsWith(".java")) sources.add(source(path, git("show", tree + ":" + path)));
      }
      if (sources.isEmpty()) continue;
      var findings = check(sources);
      findings.forEach(System.err::println);
      if (!findings.isEmpty()) System.exit(1);
    }
  }
}
