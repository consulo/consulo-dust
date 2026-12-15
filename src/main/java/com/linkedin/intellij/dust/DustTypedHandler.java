package com.linkedin.intellij.dust;

import com.linkedin.intellij.dust.psi.DustCloseTag;
import com.linkedin.intellij.dust.psi.DustElseTag;
import com.linkedin.intellij.dust.psi.DustPsiUtil;
import com.linkedin.intellij.dust.psi.DustTypes;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.CaretModel;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.editor.action.TypedHandlerDelegate;
import consulo.language.file.FileViewProvider;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import jakarta.annotation.Nonnull;

/**
 * Based on the intellij mustache plugin
 *
 * @author yzhang
 * @since 2013-06-04
 */
@ExtensionImpl
public class DustTypedHandler extends TypedHandlerDelegate {
//    @Override
//    public Result beforeCharTyped(char c, Project project, Editor editor, PsiFile file, FileType fileType) {
//        int offset = editor.getCaretModel().getOffset();
//
//        if (offset == 0 || offset > editor.getDocument().getTextLength()) {
//            return Result.CONTINUE;
//        }
//
//        String previousChar = editor.getDocument().getText(new TextRange(offset - 1, offset));
//
//        if (file.getViewProvider() instanceof DustFileViewProvider) {
//            PsiDocumentManager.getInstance(project).commitAllDocuments();
//
//            // we suppress the built-in "}" auto-complete when we see "{{"
//            if (c == '{' && previousChar.equals("{")) {
//                // since the "}" autocomplete is built in to IDEA, we need to hack around it a bit by
//                // intercepting it before it is inserted, doing the work of inserting for the user
//                // by inserting the '{' the user just typed...
//                editor.getDocument().insertString(offset, Character.toString(c));
//                // ... and position their caret after it as they'd expect...
//                editor.getCaretModel().moveToOffset(offset + 1);
//
//                // ... then finally telling subsequent responses to this charTyped to do nothing
//                return Result.STOP;
//            }
//        }
//
//        return Result.CONTINUE;
//    }

    @Override
    @RequiredReadAction
    public Result charTyped(char c, Project project, Editor editor, @Nonnull PsiFile file) {
        int offset = editor.getCaretModel().getOffset();
        FileViewProvider provider = file.getViewProvider();

        if (offset < 2 || offset > editor.getDocument().getTextLength()) {
            return Result.CONTINUE;
        }

        String previousChar = editor.getDocument().getText(new TextRange(offset - 2, offset - 1));

        // if we're looking at a closing brace, then auto complete the closing tag
        if (provider instanceof DustFileViewProvider && c == '}' && !previousChar.equals("\\") && !previousChar.equals("/")) {
            autoInsertCloseTag(project, offset, editor, provider);
            adjustFormatting(project, offset, editor, file, provider);
        }

        return Result.CONTINUE;
    }

    /**
     * When appropriate, auto-inserts closing tags.  i.e.  When "{#tagName}" or "{^tagName} is typed,
     * {/tagName} is automatically inserted
     */
    @RequiredReadAction
    private void autoInsertCloseTag(Project project, int offset, Editor editor, FileViewProvider provider) {
        PsiDocumentManager.getInstance(project).commitAllDocuments();

        PsiElement elementAtCaret = provider.findElementAt(offset - 1, DustLanguage.class);

        PsiElement openTag = DustPsiUtil.findParentOpenTagElement(elementAtCaret);

        String tagName = getTagName(openTag);

        if (!tagName.isBlank()) {
            boolean addCloseTag = true;
            for (PsiElement sibling = openTag.getNextSibling(); sibling != null; sibling = sibling.getNextSibling()) {
                if (sibling instanceof DustCloseTag closeTag && getTagName(closeTag).equals(tagName)) {
                    addCloseTag = false;
                    break;
                }
            }

            if (addCloseTag) {
                // insert the corresponding close tag
                editor.getDocument().insertString(offset, "{/" + tagName + "}");
            }
        }
    }

    @RequiredReadAction
    private String getTagName(PsiElement tag) {
        if (tag == null) {
            return "";
        }

        PsiElement[] children = tag.getChildren();
        if (children.length < 2) {
            return "";
        }

        PsiElement tagNameEl = children[0], indexDeref = children[1];
        if (tagNameEl.getNode().getElementType() != DustTypes.TAG_NAME) {
            return "";
        }

        String tagName = tagNameEl.getText();
        if (indexDeref.getNode().getElementType() == DustTypes.INDEX_DEREF) {
            tagName += indexDeref.getText();
        }
        return tagName;
    }

    /**
     * When appropriate, automatically reduce the indentation for else tags "{:else}"
     */
    private void adjustFormatting(Project project, int offset, Editor editor, PsiFile file, FileViewProvider provider) {
        PsiElement elementAtCaret = provider.findElementAt(offset - 1, DustLanguage.class);
        PsiElement elseParent = PsiTreeUtil.findFirstParent(elementAtCaret, true, element -> element instanceof DustElseTag);

        // run the formatter if the user just completed typing a SIMPLE_INVERSE or a CLOSE_BLOCK_STACHE
        if (elseParent != null) {
            // grab the current caret position (AutoIndentLinesHandler is about to mess with it)
            PsiDocumentManager.getInstance(project).commitAllDocuments();
            CaretModel caretModel = editor.getCaretModel();
            CodeStyleManager codeStyleManager = CodeStyleManager.getInstance(project);
            codeStyleManager.adjustLineIndent(file, editor.getDocument().getLineStartOffset(caretModel.getLogicalPosition().line));
        }
    }
}
