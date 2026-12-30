// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.lint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UMathLintTest {
    @TempDir
    Path tempDir;

    private record CompileResult(boolean success, List<Diagnostic<? extends JavaFileObject>> diagnostics) {
        long countRule(String rule, Diagnostic.Kind kind) {
            String tag = "[" + rule + "]";
            return diagnostics.stream()
                    .filter(d -> d.getKind() == kind && d.getMessage(null).contains(tag))
                    .count();
        }
    }

    private CompileResult compile(String name, String source, String... args) throws IOException {
        Path file = Files.writeString(tempDir.resolve(name + ".java"), source);
        List<String> options = new ArrayList<>(List.of(
                "-d", tempDir.toString(),
                "-cp", System.getProperty("umath.jar.path"),
                "-processorpath", System.getProperty("umath.lint.jar.path")));
        options.addAll(List.of(args));

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager files = compiler.getStandardFileManager(diagnostics, null, null)) {
            boolean success = compiler.getTask(null, files, diagnostics, options, null, files.getJavaFileObjects(file))
                    .call();
            return new CompileResult(success, diagnostics.getDiagnostics());
        }
    }

    @Test
    void detectsAllFiveMisuseRules() throws IOException {
        String source = """
            import dev.gateguardian.umath.Unsigned;

            class Bad {
                @Unsigned int field = -1;

                boolean cmp(@Unsigned int a, @Unsigned int b) {
                    return a < b;
                }

                int divide(@Unsigned int a, int b) {
                    return a / b;
                }

                int remainder(@Unsigned int a, int b) {
                    return a % b;
                }

                int divAssign(@Unsigned int a) {
                    a /= 2;
                    return a;
                }

                int shift(@Unsigned int a) {
                    return a >> 1;
                }

                int shiftAssign(@Unsigned int a) {
                    a >>= 1;
                    return a;
                }

                int byteUshr(@Unsigned byte a) {
                    return a >>> 1;
                }

                long widenLocal(@Unsigned int a) {
                    long x = a;
                    return x;
                }

                long widenReturn(@Unsigned int a) {
                    return a;
                }

                long widenField() {
                    return field;
                }

                long widenArray(@Unsigned byte[] arr) {
                    int x = arr[0];
                    return x;
                }

                long widenArg(@Unsigned int a) {
                    return Math.abs((long) a);
                }

                long widenCall(@Unsigned int a) {
                    return takeLong(a);
                }

                long takeLong(long v) {
                    return v;
                }

                String concat(@Unsigned long a) {
                    return "val=" + a;
                }

                String concatAssign(@Unsigned int a) {
                    String s = "x=";
                    s += a;
                    return s;
                }

                String valueOf(@Unsigned long a) {
                    return String.valueOf(a);
                }
            }
            """;

        CompileResult res = compile("Bad", source, "-Xplugin:UMathLint");
        assertFalse(res.success(), "Expected compilation errors");
        for (String suggestion : List.of("UMath.lt or UMath.compare", "UMath.div.", "UMath.rem.")) {
            assertTrue(
                    res.diagnostics().stream().anyMatch(d -> d.getMessage(null).contains(suggestion)),
                    "Missing suggestion " + suggestion);
        }
        assertEquals(
                1,
                res.countRule(UMathLintScanner.RULE_SIGNED_COMPARISON, Diagnostic.Kind.ERROR),
                res.diagnostics().toString());
        assertEquals(
                3,
                res.countRule(UMathLintScanner.RULE_SIGNED_DIVISION, Diagnostic.Kind.ERROR),
                res.diagnostics().toString());
        assertEquals(
                3,
                res.countRule(UMathLintScanner.RULE_SIGNED_RIGHT_SHIFT, Diagnostic.Kind.ERROR),
                res.diagnostics().toString());
        assertEquals(
                5,
                res.countRule(UMathLintScanner.RULE_IMPLICIT_SIGN_EXTENSION, Diagnostic.Kind.ERROR),
                res.diagnostics().toString());
        assertEquals(
                3,
                res.countRule(UMathLintScanner.RULE_SIGNED_STRING_CONCAT, Diagnostic.Kind.ERROR),
                res.diagnostics().toString());
    }

    @Test
    void allowsSafeIdiomsAndSuppression() throws IOException {
        String source = """
            import dev.gateguardian.umath.UMath;
            import dev.gateguardian.umath.Unsigned;

            record Packet(@Unsigned int len, @Unsigned byte tag) {}

            class Good {
                boolean eq(@Unsigned int a, @Unsigned int b) {
                    return a == b || a != b;
                }

                boolean cmp(@Unsigned int a, @Unsigned int b) {
                    return UMath.lt(a, b) && UMath.ge(b, a);
                }

                int divide(@Unsigned int a, @Unsigned int b) {
                    return UMath.div(a, b) + UMath.rem(a, b);
                }

                int shift(@Unsigned int a, @Unsigned byte b) {
                    return (a >>> 1) + (UMath.toUnsignedInt(b) >>> 1);
                }

                long widenAndMask(@Unsigned byte b, @Unsigned short s, @Unsigned int i) {
                    final long mask = 0xFFFFL;
                    int bi = b & 0xFF;
                    int si = s & 0xFFFF;
                    long il = i & 0xFFFF_FFFFL;
                    return bi + si + il + UMath.toUnsignedLong(i) + UMath.toUnsignedInt(b)
                            + (b & 0x7F) + (mask & i) + (s & (0xFF));
                }

                String fmt(@Unsigned long a, Packet p) {
                    return "val=" + UMath.toUnsignedString(a) + ":" + UMath.toUnsignedString(p.len());
                }

                int signedStuff(int x, int y) {
                    long l = x;
                    return x < y ? x / y : (x >> 1) + (int) l;
                }

                @SuppressWarnings("umath")
                boolean suppressed(@Unsigned int a, @Unsigned int b) {
                    return a < b && (a / b) > 0;
                }
            }
            """;

        CompileResult res = compile("Good", source, "-Xplugin:UMathLint");
        assertTrue(res.success(), "Unexpected diagnostics: " + res.diagnostics());
    }

    @Test
    void checksUnsignedResultsFromTheCoreJar() throws IOException {
        String source = """
            import static dev.gateguardian.umath.UInts.u64Bits;
            import dev.gateguardian.umath.*;
            import java.nio.ByteBuffer;

            class RawResults {
                void read(byte[] data, ByteBuffer buffer) {
                    boolean negative = UMath.parseU32("4294967295") < 0;
                    boolean less = UArrays.max(data) < (byte) 0;
                    boolean smaller = UMath.offsetSaturated(1L, -2L) < 0L;
                    boolean larger = UMath.sqrt(-1) > 42;
                    int quotient = UMath.readU32BE(data, 0) / 2;
                    long remainder = UMath.addSaturated(1L, 2L) % 2L;
                    int shift = U32.MAX.bits() >> 1;
                    String text = "limbs=" + U128.MAX.highBits() + U128.MAX.lowBits();
                    long extended = UMath.readU32LE(buffer, 0);
                    int wrongWidth = UMath.div(UMath.parseU8("255"), 2);
                    U64 widened = u64Bits(U32.MAX.bits());
                }
            }
            """;
        CompileResult result = compile("RawResults", source, "--release", "8", "-Xlint:-options");
        assertFalse(result.success());
        String diagnostics = result.diagnostics().toString();
        assertEquals(4, result.countRule(UMathLintScanner.RULE_SIGNED_COMPARISON, Diagnostic.Kind.ERROR), diagnostics);
        assertEquals(2, result.countRule(UMathLintScanner.RULE_SIGNED_DIVISION, Diagnostic.Kind.ERROR), diagnostics);
        assertEquals(1, result.countRule(UMathLintScanner.RULE_SIGNED_RIGHT_SHIFT, Diagnostic.Kind.ERROR), diagnostics);
        assertEquals(
                2, result.countRule(UMathLintScanner.RULE_SIGNED_STRING_CONCAT, Diagnostic.Kind.ERROR), diagnostics);
        assertEquals(
                3, result.countRule(UMathLintScanner.RULE_IMPLICIT_SIGN_EXTENSION, Diagnostic.Kind.ERROR), diagnostics);
    }

    @Test
    void allowsExplicitWideningAndSignedResultsFromTheCoreJar() throws IOException {
        String source = """
            import static dev.gateguardian.umath.UInts.u32Bits;
            import dev.gateguardian.umath.*;

            class SafeResults {
                void read(byte[] data) {
                    @Unsigned int raw = UMath.readU32BE(data, 0);
                    U64 size = u32Bits(raw).toU64();
                    long end = UMath.addExact(1L, UMath.toUnsignedLong(raw));
                    byte half = UMath.div(UMath.parseU8("255"), (byte) 2);
                    int unsigned = UMath.toUnsignedInt(U8.MAX.bits()) / 2;
                    String label = "size=" + UMath.toUnsignedLong(U32.MAX.bits());
                    boolean failed = UMath.checkedAdd(raw, 1) < 0;
                    boolean less = UMath.compare(raw, 0) < 0;
                    boolean absent = UArrays.binarySearch(data, U8.MAX.bits()) < 0;
                    int bytes = UMath.writeDecAscii(data, 0, raw) / 2;
                    boolean shorter = UMath.leadingZeros(raw) < UMath.decimalLength(raw);
                    boolean sameExponent = UMath.log2(raw) <= UMath.log10(raw);
                    byte offset = UMath.offsetSaturated(UMath.parseU8("255"), -10);
                    boolean backwards = U32.ZERO.trySignedDiff(U32.ONE).getAsInt() < 0;
                    String text = UMath.toUnsignedString(UMath.mul(raw, 2));
                }
            }
            """;
        CompileResult result = compile("SafeResults", source);
        assertTrue(result.success(), result.diagnostics().toString());
        assertTrue(result.diagnostics().isEmpty(), result.diagnostics().toString());
    }

    @Test
    void detectsRecordComponentMisuse() throws IOException {
        String source = """
            import dev.gateguardian.umath.Unsigned;

            record Rec(@Unsigned int len) {
                boolean bad(Rec other) {
                    return this.len() < other.len();
                }
            }
            """;
        CompileResult res = compile("Rec", source, "-Xplugin:UMathLint");
        assertFalse(res.success());
        assertEquals(
                1,
                res.countRule(UMathLintScanner.RULE_SIGNED_COMPARISON, Diagnostic.Kind.ERROR),
                res.diagnostics().toString());
    }

    @Test
    void honorsWarnAndOffModes() throws IOException {
        String source = """
            import dev.gateguardian.umath.Unsigned;

            class WarnMe {
                boolean f(@Unsigned int a, @Unsigned int b) {
                    return a > b;
                }
            }
            """;
        CompileResult warnRes = compile("WarnMe", source, "-Xplugin:UMathLint warn");
        assertTrue(warnRes.success(), "warn mode should succeed: " + warnRes.diagnostics());
        assertEquals(1, warnRes.countRule(UMathLintScanner.RULE_SIGNED_COMPARISON, Diagnostic.Kind.WARNING));

        CompileResult disabled = compile("WarnMe", source, "-Xplugin:UMathLint off");
        assertTrue(disabled.success(), disabled.diagnostics().toString());
        assertTrue(disabled.diagnostics().isEmpty(), disabled.diagnostics().toString());
    }

    @Test
    void reportsEachAnalyzedClassOnceAndRespectsAnnotationIdentity() throws IOException {
        String source = """
            import dev.gateguardian.umath.Unsigned;
            import java.lang.annotation.*;
            import java.util.function.IntSupplier;

            class First {
                boolean compare(@Unsigned int value) { return value > 0; }
                long outer(@Unsigned int value) {
                    IntSupplier supplier = () -> { return value; };
                    return supplier.getAsInt();
                }
            }
            class Other {
                @Target(ElementType.TYPE_USE) @interface Unsigned {}
                boolean compare(@Unsigned long value) { return value > 0; }
            }
            class Last {
                static class Nested {
                    boolean compare(@Unsigned short value) { return value > 0; }
                }
            }
            """;
        CompileResult result = compile("First", source, "-Xplugin:UMathLint warn");
        assertTrue(result.success(), result.diagnostics().toString());
        assertEquals(2, result.countRule(UMathLintScanner.RULE_SIGNED_COMPARISON, Diagnostic.Kind.WARNING));
        assertEquals(0, result.countRule(UMathLintScanner.RULE_IMPLICIT_SIGN_EXTENSION, Diagnostic.Kind.WARNING));
    }

    @Test
    void checksWideningInAssignmentsArraysAndVarargs() throws IOException {
        String source = """
            import dev.gateguardian.umath.Unsigned;
            class Widening {
                Widening(long... args) {}
                void consume(int first, long... rest) {}
                void call(@Unsigned int x, @Unsigned byte b) {
                    short s = b;
                    long total = 0L;
                    total += x;
                    total |= b;
                    long[] values = { x, b };
                    int high = b & 0x100;
                    int mixed = b + 'A';
                    consume(x, x, b);
                    consume(x, new long[] { 1 });
                    new Widening(0L, x);
                }
            }
            """;
        CompileResult result = compile("Widening", source, "-Xplugin:UMathLint warn");
        assertTrue(result.success(), result.diagnostics().toString());
        assertEquals(10, result.countRule(UMathLintScanner.RULE_IMPLICIT_SIGN_EXTENSION, Diagnostic.Kind.WARNING));
    }

    @Test
    void suppressesOnlyTheNamedRules() throws IOException {
        String source = """
            import dev.gateguardian.umath.Unsigned;
            class Suppression {
                @SuppressWarnings({"unused", "umath:signed-comparison"})
                boolean compare(@Unsigned int x) {
                    @SuppressWarnings("umath:implicit-sign-extension") long y = x;
                    return x > 0 && x % 2 == 1;
                }
            }
            """;
        CompileResult result = compile("Suppression", source, "-Xplugin:UMathLint warn");
        assertTrue(result.success(), result.diagnostics().toString());
        assertEquals(1, result.diagnostics().size(), result.diagnostics().toString());
        assertEquals(1, result.countRule(UMathLintScanner.RULE_SIGNED_DIVISION, Diagnostic.Kind.WARNING));
    }

    @Test
    void leavesInvalidAnnotationsAndExpressionsToJavac() throws IOException {
        String source = """
            import dev.gateguardian.umath.Unsigned;
            class Invalid {
                @SuppressWarnings(7)
                boolean compare(@Unsigned int x) { return x < 1; }
                double bad(@Unsigned byte b) { return b & 1.0; }
            }
            """;
        CompileResult result = compile("Invalid", source, "-Xplugin:UMathLint warn");
        assertFalse(result.success());
        assertEquals(
                2,
                result.diagnostics().stream()
                        .filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                        .count());
    }

    @Test
    void autoStartsFromProcessorPathWithoutFlags() throws IOException {
        String source = """
            import dev.gateguardian.umath.Unsigned;

            class AutoStart {
                String bad(@Unsigned int a) {
                    return "x=" + a;
                }
            }
            """;
        CompileResult res = compile("AutoStart", source);
        assertFalse(res.success(), "autoStart plugin should fail compilation");
        assertEquals(1, res.countRule(UMathLintScanner.RULE_SIGNED_STRING_CONCAT, Diagnostic.Kind.ERROR));
    }
}
