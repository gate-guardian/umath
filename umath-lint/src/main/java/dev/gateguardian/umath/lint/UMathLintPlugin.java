// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.lint;

import com.sun.source.util.JavacTask;
import com.sun.source.util.Plugin;
import com.sun.source.util.TaskEvent;
import com.sun.source.util.TaskListener;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;
import java.util.Locale;
import javax.tools.Diagnostic;

/**
 * Checks signed operations on {@code @Unsigned} primitives. Defaults to {@code error} when
 * discovered on the processor path. Use {@code -Xplugin:UMathLint warn} or
 * {@code -Xplugin:UMathLint off} to change the severity.
 */
public final class UMathLintPlugin implements Plugin {
    /** Plugin name accepted by {@code -Xplugin:UMathLint}. */
    public static final String NAME = "UMathLint";

    public UMathLintPlugin() {}

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public boolean autoStart() {
        return true;
    }

    @Override
    public void init(JavacTask task, String... args) {
        String mode = args.length == 0 ? "error" : args[0].toLowerCase(Locale.ROOT);
        Diagnostic.Kind severity = switch (mode) {
            case "error" -> Diagnostic.Kind.ERROR;
            case "warn" -> Diagnostic.Kind.WARNING;
            case "off" -> null;
            default -> throw new IllegalArgumentException("Expected UMathLint error, warn or off, got " + mode);
        };
        if (severity == null) {
            return;
        }

        Trees trees = Trees.instance(task);
        task.addTaskListener(new TaskListener() {
            @Override
            public void finished(TaskEvent event) {
                if (event.getKind() != TaskEvent.Kind.ANALYZE || event.getTypeElement() == null) {
                    return;
                }
                TreePath path = trees.getPath(event.getTypeElement());
                if (path != null) {
                    // Keep cached declarations local to this completed type analysis.
                    new UMathLintScanner(trees, severity).scan(path, null);
                }
            }
        });
    }
}
