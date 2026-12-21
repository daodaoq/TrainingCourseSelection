import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.tools.*;

/**
 * Checks Java control statements using the JDK parser, so comments, strings and nested
 * if/else expressions are handled according to Java syntax.
 *
 * Usage: java scripts/JavaBraces.java [--fix] backend
 */
class JavaBraces {
    public static void main(String[] args) throws IOException {
        boolean fix = Arrays.asList(args).contains("--fix");
        Path root = Path.of(args[args.length - 1]);
        List<Path> paths;
        try (var files = Files.walk(root)) {
            paths = files.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> p.toString().replace('\\', '/').contains("/src/"))
                    .sorted().toList();
        }

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        int violations = 0;
        int changed = 0;
        try (var manager = compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(null, manager, null, List.of("-proc:none"),
                    null, manager.getJavaFileObjectsFromPaths(paths));
            var positions = Trees.instance(task).getSourcePositions();
            for (var unit : task.parse()) {
                Path path = Path.of(unit.getSourceFile().toUri());
                String source = Files.readString(path);
                var inserts = new TreeMap<Integer, StringBuilder>(Comparator.reverseOrder());
                int[] count = {0};
                new TreeScanner<Void, Void>() {
                    private void brace(StatementTree statement) {
                        if (statement == null) {
                            return;
                        }
                        if (statement instanceof BlockTree block) {
                            if (block.getStatements().isEmpty()) {
                                return;
                            }
                            int start = Math.toIntExact(positions.getStartPosition(unit, block));
                            int end = Math.toIntExact(positions.getEndPosition(unit, block));
                            var lineMap = unit.getLineMap();
                            var first = block.getStatements().get(0);
                            var last = block.getStatements().get(block.getStatements().size() - 1);
                            if (lineMap.getLineNumber(start)
                                    == lineMap.getLineNumber(positions.getStartPosition(unit, first))) {
                                inserts.computeIfAbsent(start + 1, k -> new StringBuilder()).append("\n");
                                count[0]++;
                            }
                            if (lineMap.getLineNumber(end - 1)
                                    == lineMap.getLineNumber(positions.getEndPosition(unit, last) - 1)) {
                                inserts.computeIfAbsent(end - 1, k -> new StringBuilder()).append("\n");
                                count[0]++;
                            }
                            return;
                        }
                        int start = Math.toIntExact(positions.getStartPosition(unit, statement));
                        int end = Math.toIntExact(positions.getEndPosition(unit, statement));
                        if (start < 0 || end <= start) {
                            throw new IllegalArgumentException("Invalid source position in " + path);
                        }
                        inserts.computeIfAbsent(start, k -> new StringBuilder()).append("{\n");
                        inserts.computeIfAbsent(end, k -> new StringBuilder()).insert(0, "\n}");
                        count[0]++;
                    }

                    @Override
                    public Void visitIf(IfTree node, Void unused) {
                        brace(node.getThenStatement());
                        if (!(node.getElseStatement() instanceof IfTree)) {
                            brace(node.getElseStatement());
                        }
                        return super.visitIf(node, unused);
                    }

                    @Override
                    public Void visitForLoop(ForLoopTree node, Void unused) {
                        brace(node.getStatement());
                        return super.visitForLoop(node, unused);
                    }

                    @Override
                    public Void visitEnhancedForLoop(EnhancedForLoopTree node, Void unused) {
                        brace(node.getStatement());
                        return super.visitEnhancedForLoop(node, unused);
                    }

                    @Override
                    public Void visitWhileLoop(WhileLoopTree node, Void unused) {
                        brace(node.getStatement());
                        return super.visitWhileLoop(node, unused);
                    }

                    @Override
                    public Void visitDoWhileLoop(DoWhileLoopTree node, Void unused) {
                        brace(node.getStatement());
                        return super.visitDoWhileLoop(node, unused);
                    }
                }.scan(unit, null);
                if (count[0] > 0) {
                    violations += count[0];
                    changed++;
                    if (fix) {
                        StringBuilder result = new StringBuilder(source);
                        inserts.forEach((offset, value) -> result.insert(offset.intValue(), value));
                        Files.writeString(path, result);
                    } else {
                        System.err.println(path + ": " + count[0] + " control-block violations");
                    }
                }
            }
        }
        System.out.printf("%d Java files, %d control-block violations in %d files%n", paths.size(), violations, changed);
        if (!fix && violations > 0) {
            System.exit(1);
        }
    }
}
