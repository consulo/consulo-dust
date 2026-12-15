package com.linkedin.intellij.dust.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;

/**
 * @author yzhang
 * @since 2013-03-11
 */
public class DustPsiUtil {
    public static DustOpenTag findParentOpenTagElement(PsiElement element) {
        return PsiTreeUtil.getParentOfType(element, DustOpenTag.class);
    }

    public static DustCloseTag findParentCloseTagElement(PsiElement element) {
        return PsiTreeUtil.getParentOfType(element, DustCloseTag.class);
    }

    public static boolean isNonRootStatementsElement(PsiElement element) {
        // we're a non-root statements if we're of type statements, and we have a statements parent
        return isStatements(element)
            && PsiTreeUtil.findFirstParent(element, true, DustPsiUtil::isStatements) != null;
    }

    private static boolean isStatements(PsiElement element) {
        return element.getNode() != null && element.getNode().getElementType() == DustTypes.STATEMENTS;
    }

    public static DustSelfCloseTag findParentPartialTagElement(PsiElement element) {
        return (DustSelfCloseTag) PsiTreeUtil.findFirstParent(
            element,
            true,
            elem -> elem instanceof DustSelfCloseTag
                && elem.getFirstChild() != null
                && elem.getFirstChild().getNode() != null
                && elem.getFirstChild().getNode().getElementType() == DustTypes.PARTIAL
        );
    }
}
