// Copyright 2026 Petri Koistinen
// SPDX-License-Identifier: Apache-2.0

import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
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

  private static String readNulString(InputStream in) throws IOException {
    var out = new ByteArrayOutputStream();
    int b;
    while ((b = in.read()) > 0) {
      out.write(b);
    }
    if (b < 0 && out.size() == 0) return null;
    if (b < 0) throw new IOException("Git snapshot unavailable");
    return out.toString(StandardCharsets.UTF_8);
  }

  private static List<JavaFileObject> readSnapshot(InputStream in) throws Exception {
    var sources = new ArrayList<JavaFileObject>();
    for (String header; (header = readNulString(in)) != null; ) {
      if (!header.startsWith("blob ")) throw new IOException("Git snapshot unavailable");
      String rest = header.substring("blob ".length());
      int space = rest.indexOf(' ');
      if (space <= 0) throw new IOException("Git snapshot unavailable");
      int size = Integer.parseInt(rest.substring(0, space));
      if (size < 0) throw new IOException("Git snapshot unavailable");
      String path = rest.substring(space + 1);
      byte[] content = in.readNBytes(size);
      if (content.length != size || in.read() != 0) throw new IOException("Git snapshot unavailable");
      if (path.endsWith(".java")) {
        sources.add(source(path, new String(content, StandardCharsets.UTF_8)));
      }
    }
    return sources;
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
    var sources = readSnapshot(new BufferedInputStream(System.in));
    if (sources.isEmpty()) return;
    var findings = check(sources);
    findings.forEach(System.err::println);
    if (!findings.isEmpty()) System.exit(1);
  }
}
