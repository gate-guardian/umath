// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.lint;

import com.sun.source.tree.AnnotatedTypeTree;
import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.ArrayAccessTree;
import com.sun.source.tree.ArrayTypeTree;
import com.sun.source.tree.ConditionalExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.TypeCastTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.lang.model.AnnotatedConstruct;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import org.jspecify.annotations.Nullable;

final class UnsignedTypeResolver {
    private static final String UNSIGNED_FQN = "dev.gateguardian.umath.Unsigned";

    enum Width {
        BYTE(8),
        SHORT(16),
        INT(32),
        LONG(64);

        private final int bits;

        Width(int bits) {
            this.bits = bits;
        }

        static @Nullable Width of(@Nullable TypeMirror type) {
            if (type == null) {
                return null;
            }
            return switch (type.getKind()) {
                case BYTE -> BYTE;
                case SHORT -> SHORT;
                case INT -> INT;
                case LONG -> LONG;
                default -> null;
            };
        }

        boolean fitsMask(long mask) {
            return this != LONG && (mask >>> bits) == 0;
        }

        boolean isWidenedTo(@Nullable TypeMirror target) {
            if (target == null) {
                return false;
            }
            if (target.getKind() == TypeKind.CHAR) {
                return bits < Integer.SIZE;
            }
            if (target.getKind() == TypeKind.FLOAT || target.getKind() == TypeKind.DOUBLE) {
                return true;
            }
            Width other = of(target);
            return other != null && other.bits > bits;
        }
    }

    private final Trees trees;
    private final Map<Element, Boolean> unsignedScalars = new HashMap<>();

    UnsignedTypeResolver(Trees trees) {
        this.trees = trees;
    }

    @Nullable
    Width unsignedWidth(TreePath path) {
        TypeMirror type = trees.getTypeMirror(path);
        Width width = Width.of(type);
        return width != null && isUnsigned(path, type, false) ? width : null;
    }

    private boolean isUnsigned(TreePath path, @Nullable TypeMirror type, boolean component) {
        if (hasUnsignedType(type, component)) {
            return true;
        }
        Tree leaf = path.getLeaf();
        if (leaf instanceof ParenthesizedTree paren) {
            return isUnsignedChild(path, paren.getExpression(), component);
        }
        if (leaf instanceof ConditionalExpressionTree conditional) {
            return isUnsignedChild(path, conditional.getTrueExpression(), component)
                    || isUnsignedChild(path, conditional.getFalseExpression(), component);
        }
        if (leaf instanceof ArrayAccessTree access) {
            return isUnsignedChild(path, access.getExpression(), true);
        }
        if (leaf instanceof TypeCastTree cast) {
            return hasUnsignedTypeTree(cast.getType(), path, component);
        }
        if (!(leaf instanceof IdentifierTree
                || leaf instanceof MemberSelectTree
                || leaf instanceof MethodInvocationTree)) {
            return false;
        }

        Element element = trees.getElement(path);
        if (element == null) {
            return false;
        }
        // A use-site annotation was checked above. Only the declaration is stable across uses.
        if (component) {
            return isUnsignedDeclaration(element, true);
        }
        return unsignedScalars.computeIfAbsent(element, e -> isUnsignedDeclaration(e, false));
    }

    private boolean isUnsignedDeclaration(Element element, boolean component) {
        TypeMirror declared;
        if (element instanceof ExecutableElement method) {
            // javac 17 and 21 can omit return type annotations when reading a dependency.
            if (hasUnsignedAnnotation(method)) {
                return true;
            }
            declared = method.getReturnType();
        } else {
            declared = element.asType();
        }
        if (hasUnsignedType(declared, component)) {
            return true;
        }

        // javac may only expose the type-use annotation on the declaration's syntax tree.
        TreePath declaration = trees.getPath(element);
        if (declaration == null) {
            return false;
        }
        if (declaration.getLeaf() instanceof VariableTree variable) {
            return hasUnsignedAnnotations(variable.getModifiers().getAnnotations(), declaration)
                    || hasUnsignedTypeTree(variable.getType(), declaration, component);
        }
        if (declaration.getLeaf() instanceof MethodTree method) {
            return hasUnsignedAnnotations(method.getModifiers().getAnnotations(), declaration)
                    || hasUnsignedTypeTree(method.getReturnType(), declaration, component);
        }
        return false;
    }

    private boolean isUnsignedChild(TreePath parent, Tree child, boolean component) {
        TreePath path = new TreePath(parent, child);
        return isUnsigned(path, trees.getTypeMirror(path), component);
    }

    private static boolean hasUnsignedType(@Nullable TypeMirror type, boolean component) {
        if (component && type instanceof ArrayType array) {
            type = array.getComponentType();
        }
        return type != null && hasUnsignedAnnotation(type);
    }

    private static boolean hasUnsignedAnnotation(AnnotatedConstruct declaration) {
        for (AnnotationMirror annotation : declaration.getAnnotationMirrors()) {
            if (isNamedType(annotation.getAnnotationType(), UNSIGNED_FQN)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasUnsignedTypeTree(@Nullable Tree type, TreePath declaration, boolean component) {
        if (component && type instanceof ArrayTypeTree array) {
            type = array.getType();
        }
        return type instanceof AnnotatedTypeTree annotated
                && hasUnsignedAnnotations(annotated.getAnnotations(), declaration);
    }

    private boolean hasUnsignedAnnotations(List<? extends AnnotationTree> annotations, TreePath declaration) {
        for (AnnotationTree annotation : annotations) {
            Tree name = annotation.getAnnotationType();
            TypeMirror type = trees.getTypeMirror(new TreePath(declaration, name));
            if (isNamedType(type, UNSIGNED_FQN) || (type == null && UNSIGNED_FQN.equals(name.toString()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isNamedType(@Nullable TypeMirror type, String name) {
        return type instanceof DeclaredType declared
                && declared.asElement() instanceof TypeElement element
                && name.contentEquals(element.getQualifiedName());
    }

    static boolean isStringType(@Nullable TypeMirror type) {
        return isNamedType(type, "java.lang.String");
    }
}
