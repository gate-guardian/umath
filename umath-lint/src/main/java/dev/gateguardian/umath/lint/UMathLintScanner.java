// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.lint;

import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompoundAssignmentTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.LambdaExpressionTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.NewArrayTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.ReturnTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;
import dev.gateguardian.umath.lint.UnsignedTypeResolver.Width;
import java.util.List;
import java.util.Locale;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;
import org.jspecify.annotations.Nullable;

final class UMathLintScanner extends TreePathScanner<@Nullable Void, @Nullable Void> {
    static final String RULE_SIGNED_COMPARISON = "umath:signed-comparison";
    static final String RULE_SIGNED_DIVISION = "umath:signed-division";
    static final String RULE_SIGNED_RIGHT_SHIFT = "umath:signed-right-shift";
    static final String RULE_IMPLICIT_SIGN_EXTENSION = "umath:implicit-sign-extension";
    static final String RULE_SIGNED_STRING_CONCAT = "umath:signed-string-concat";

    private final Trees trees;
    private final UnsignedTypeResolver resolver;
    private final Diagnostic.Kind diagnosticKind;

    UMathLintScanner(Trees trees, Diagnostic.Kind diagnosticKind) {
        this.trees = trees;
        this.resolver = new UnsignedTypeResolver(trees);
        this.diagnosticKind = diagnosticKind;
    }

    private void report(String rule, String message, Tree node) {
        TreePath current = getCurrentPath();
        if (isSuppressed(current, rule)) {
            return;
        }
        trees.printMessage(diagnosticKind, "[" + rule + "] " + message, node, current.getCompilationUnit());
    }

    private boolean isSuppressed(TreePath path, String rule) {
        for (TreePath p = path; p != null; p = p.getParentPath()) {
            Tree leaf = p.getLeaf();
            if (!(leaf instanceof VariableTree || leaf instanceof MethodTree || leaf instanceof ClassTree)) {
                continue;
            }
            Element element = trees.getElement(p);
            if (element == null) {
                continue;
            }
            // A proxy for an ill-typed @SuppressWarnings can throw while javac reports the error.
            for (AnnotationMirror annotation : element.getAnnotationMirrors()) {
                if ("java.lang.SuppressWarnings"
                                .equals(annotation.getAnnotationType().toString())
                        && suppresses(annotation, rule)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean suppresses(AnnotationMirror annotation, String rule) {
        for (AnnotationValue value : annotation.getElementValues().values()) {
            if (!(value.getValue() instanceof List<?> keys)) {
                continue;
            }
            for (Object key : keys) {
                if (key instanceof AnnotationValue item
                        && item.getValue() instanceof String name
                        && ("all".equals(name) || "umath".equals(name) || rule.equals(name))) {
                    return true;
                }
            }
        }
        return false;
    }

    private void checkImplicitWidening(ExpressionTree expression, @Nullable TypeMirror target) {
        // If even a byte cannot widen to this type, no unsigned operand can.
        if (target == null || !Width.BYTE.isWidenedTo(target)) {
            return;
        }
        Width width = resolver.unsignedWidth(new TreePath(getCurrentPath(), expression));
        if (width != null && width.isWidenedTo(target)) {
            reportWidening(width, target, expression);
        }
    }

    private void reportWidening(Width from, TypeMirror target, Tree node) {
        String conversion = switch (target.getKind()) {
            case SHORT -> "(short) UMath.toUnsignedInt";
            case INT -> "UMath.toUnsignedInt";
            case LONG -> "UMath.toUnsignedLong";
            case FLOAT -> "UMath.toUnsignedFloat";
            case DOUBLE -> "UMath.toUnsignedDouble";
            default -> null;
        };
        if (conversion == null) {
            return;
        }
        report(
                RULE_IMPLICIT_SIGN_EXTENSION,
                "Implicit sign-extending conversion of @Unsigned "
                        + from.name().toLowerCase(Locale.ROOT)
                        + " to " + target.getKind().name().toLowerCase(Locale.ROOT)
                        + ". Keep the original width or widen explicitly with " + conversion + "(...).",
                node);
    }

    private void checkRightShift(TreePath operand, Tree node, boolean logical, boolean assignment) {
        Width width = resolver.unsignedWidth(operand);
        if (width == null) {
            return;
        }
        if (width == Width.BYTE || width == Width.SHORT) {
            report(
                    RULE_SIGNED_RIGHT_SHIFT,
                    "Right shift on @Unsigned " + width.name().toLowerCase(Locale.ROOT)
                            + " sign-extends to int first. Use UMath.toUnsignedInt(...) >>> n.",
                    node);
        } else if (!logical) {
            report(
                    RULE_SIGNED_RIGHT_SHIFT,
                    "Arithmetic right shift on @Unsigned operand sign-extends. Use "
                            + (assignment ? "'>>>='." : "'>>>'."),
                    node);
        }
    }

    private boolean clearsExtendedBits(TreePath mask, Width width) {
        while (mask.getLeaf() instanceof ParenthesizedTree paren) {
            mask = new TreePath(mask, paren.getExpression());
        }
        Object value;
        if (mask.getLeaf() instanceof LiteralTree literal) {
            value = literal.getValue();
        } else if (trees.getElement(mask) instanceof VariableElement variable) {
            value = variable.getConstantValue();
        } else {
            return false;
        }
        return value instanceof Number number && width.fitsMask(number.longValue());
    }

    private boolean hasUnsignedOperand(TreePath left, TreePath right) {
        return resolver.unsignedWidth(left) != null || resolver.unsignedWidth(right) != null;
    }

    private void checkDivision(Tree node, TreePath left, TreePath right) {
        if (hasUnsignedOperand(left, right)) {
            boolean divide = node.getKind() == Tree.Kind.DIVIDE || node.getKind() == Tree.Kind.DIVIDE_ASSIGNMENT;
            String method = divide ? "UMath.div" : "UMath.rem";
            report(RULE_SIGNED_DIVISION, "Signed division/remainder on @Unsigned operand. Use " + method + ".", node);
        }
    }

    private void reportStringConversion(Tree node) {
        report(
                RULE_SIGNED_STRING_CONCAT,
                "String conversion treats @Unsigned as signed. Use UMath.toUnsignedString(...).",
                node);
    }

    @Override
    public @Nullable Void visitBinary(BinaryTree node, @Nullable Void unused) {
        TreePath path = getCurrentPath();
        TreePath leftPath = new TreePath(path, node.getLeftOperand());
        TreePath rightPath = new TreePath(path, node.getRightOperand());
        Tree.Kind kind = node.getKind();

        switch (kind) {
            case LESS_THAN, LESS_THAN_EQUAL, GREATER_THAN, GREATER_THAN_EQUAL -> {
                if (hasUnsignedOperand(leftPath, rightPath)) {
                    String suggested = switch (kind) {
                        case LESS_THAN -> "UMath.lt";
                        case LESS_THAN_EQUAL -> "UMath.le";
                        case GREATER_THAN -> "UMath.gt";
                        default -> "UMath.ge";
                    };
                    report(
                            RULE_SIGNED_COMPARISON,
                            "Signed comparison on @Unsigned operand. Use " + suggested + " or UMath.compare.",
                            node);
                }
            }
            case DIVIDE, REMAINDER -> checkDivision(node, leftPath, rightPath);
            case RIGHT_SHIFT, UNSIGNED_RIGHT_SHIFT ->
                checkRightShift(leftPath, node, kind == Tree.Kind.UNSIGNED_RIGHT_SHIFT, false);
            case PLUS -> {
                TypeMirror resultType = trees.getTypeMirror(path);
                if (UnsignedTypeResolver.isStringType(resultType)) {
                    if (hasUnsignedOperand(leftPath, rightPath)) {
                        reportStringConversion(node);
                    }
                } else {
                    checkBinaryPromotion(node, leftPath, rightPath, resultType);
                }
            }
            case AND, MINUS, MULTIPLY, OR, XOR ->
                checkBinaryPromotion(node, leftPath, rightPath, trees.getTypeMirror(path));
            default -> {}
        }
        return super.visitBinary(node, null);
    }

    private void checkBinaryPromotion(BinaryTree node, TreePath left, TreePath right, @Nullable TypeMirror result) {
        if (result == null) {
            return;
        }
        Width leftWidth = resolver.unsignedWidth(left);
        Width rightWidth = resolver.unsignedWidth(right);
        if (node.getKind() == Tree.Kind.AND
                && ((leftWidth != null && clearsExtendedBits(right, leftWidth))
                        || (rightWidth != null && clearsExtendedBits(left, rightWidth)))) {
            return;
        }
        // Check the opposite operand to distinguish mixed widths from ordinary byte/short promotion.
        if (leftWidth != null && leftWidth.isWidenedTo(trees.getTypeMirror(right))) {
            reportWidening(leftWidth, result, node);
        } else if (rightWidth != null && rightWidth.isWidenedTo(trees.getTypeMirror(left))) {
            reportWidening(rightWidth, result, node);
        }
    }

    @Override
    public @Nullable Void visitCompoundAssignment(CompoundAssignmentTree node, @Nullable Void unused) {
        TreePath path = getCurrentPath();
        TreePath varPath = new TreePath(path, node.getVariable());
        TreePath exprPath = new TreePath(path, node.getExpression());
        Tree.Kind kind = node.getKind();

        switch (kind) {
            case DIVIDE_ASSIGNMENT, REMAINDER_ASSIGNMENT -> checkDivision(node, varPath, exprPath);
            case RIGHT_SHIFT_ASSIGNMENT, UNSIGNED_RIGHT_SHIFT_ASSIGNMENT ->
                checkRightShift(varPath, node, kind == Tree.Kind.UNSIGNED_RIGHT_SHIFT_ASSIGNMENT, true);
            case PLUS_ASSIGNMENT,
                    MINUS_ASSIGNMENT,
                    MULTIPLY_ASSIGNMENT,
                    AND_ASSIGNMENT,
                    OR_ASSIGNMENT,
                    XOR_ASSIGNMENT -> {
                TypeMirror target = trees.getTypeMirror(varPath);
                if (UnsignedTypeResolver.isStringType(target)) {
                    if (resolver.unsignedWidth(exprPath) != null) {
                        reportStringConversion(node);
                    }
                } else {
                    checkImplicitWidening(node.getExpression(), target);
                }
            }
            default -> {}
        }
        return super.visitCompoundAssignment(node, null);
    }

    @Override
    public @Nullable Void visitVariable(VariableTree node, @Nullable Void unused) {
        ExpressionTree init = node.getInitializer();
        if (init != null) {
            checkImplicitWidening(init, trees.getTypeMirror(getCurrentPath()));
        }
        return super.visitVariable(node, null);
    }

    @Override
    public @Nullable Void visitAssignment(AssignmentTree node, @Nullable Void unused) {
        TreePath path = getCurrentPath();
        TypeMirror targetType = trees.getTypeMirror(new TreePath(path, node.getVariable()));
        checkImplicitWidening(node.getExpression(), targetType);
        return super.visitAssignment(node, null);
    }

    @Override
    public @Nullable Void visitReturn(ReturnTree node, @Nullable Void unused) {
        ExpressionTree expression = node.getExpression();
        if (expression != null) {
            for (TreePath path = getCurrentPath(); path != null; path = path.getParentPath()) {
                Tree leaf = path.getLeaf();
                if (leaf instanceof LambdaExpressionTree || leaf instanceof ClassTree) {
                    break;
                }
                if (leaf instanceof MethodTree) {
                    if (trees.getElement(path) instanceof ExecutableElement method) {
                        checkImplicitWidening(expression, method.getReturnType());
                    }
                    break;
                }
            }
        }
        return super.visitReturn(node, null);
    }

    @Override
    public @Nullable Void visitMethodInvocation(MethodInvocationTree node, @Nullable Void unused) {
        TreePath path = getCurrentPath();
        List<? extends ExpressionTree> args = node.getArguments();
        if (!args.isEmpty() && trees.getElement(path) instanceof ExecutableElement method) {
            if (args.size() == 1
                    && "valueOf".contentEquals(method.getSimpleName())
                    && method.getEnclosingElement() instanceof TypeElement owner
                    && UnsignedTypeResolver.isStringType(owner.asType())) {
                if (resolver.unsignedWidth(new TreePath(path, args.get(0))) != null) {
                    reportStringConversion(node);
                }
            } else {
                checkCallArguments(args, method);
            }
        }
        return super.visitMethodInvocation(node, null);
    }

    @Override
    public @Nullable Void visitNewClass(NewClassTree node, @Nullable Void unused) {
        List<? extends ExpressionTree> args = node.getArguments();
        if (!args.isEmpty() && trees.getElement(getCurrentPath()) instanceof ExecutableElement constructor) {
            checkCallArguments(args, constructor);
        }
        return super.visitNewClass(node, null);
    }

    @Override
    public @Nullable Void visitNewArray(NewArrayTree node, @Nullable Void unused) {
        if (node.getInitializers() != null && trees.getTypeMirror(getCurrentPath()) instanceof ArrayType array) {
            for (ExpressionTree item : node.getInitializers()) {
                checkImplicitWidening(item, array.getComponentType());
            }
        }
        return super.visitNewArray(node, null);
    }

    private void checkCallArguments(List<? extends ExpressionTree> args, ExecutableElement method) {
        List<? extends VariableElement> params = method.getParameters();
        int fixed = method.isVarArgs() ? params.size() - 1 : params.size();
        for (int i = 0; i < Math.min(args.size(), fixed); i++) {
            checkImplicitWidening(args.get(i), params.get(i).asType());
        }
        if (method.isVarArgs() && params.get(fixed).asType() instanceof ArrayType array) {
            for (int i = fixed; i < args.size(); i++) {
                checkImplicitWidening(args.get(i), array.getComponentType());
            }
        }
    }
}
