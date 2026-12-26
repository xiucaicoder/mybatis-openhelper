package org.mybatis.openhelper.navigation;

import com.intellij.codeInsight.daemon.LineMarkerInfo;
import com.intellij.codeInsight.daemon.LineMarkerProvider;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.editor.markup.GutterIconRenderer;
import com.intellij.openapi.project.DumbService;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.xml.XmlTag;
import com.intellij.psi.xml.XmlToken;
import com.intellij.psi.xml.XmlTokenType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.mybatis.openhelper.settings.MyBatisSettingsState;
import org.mybatis.openhelper.testing.SqlPreviewDialog;

/** Keep SQL preview independent of Java navigation and the current caret. */
public final class SqlPreviewLineMarkerProvider implements LineMarkerProvider {
    static final String LABEL = "Preview MyBatis SQL (offline, sample values)";

    @Override
    public @Nullable LineMarkerInfo<?> getLineMarkerInfo(@NotNull PsiElement element) {
        if (!isPreviewTarget(element)) return null;
        return new LineMarkerInfo<>(element, element.getTextRange(), AllIcons.Actions.Execute,
                ignored -> LABEL, (event, anchor) -> preview(anchor),
                GutterIconRenderer.Alignment.RIGHT, () -> LABEL);
    }

    private static boolean isPreviewTarget(PsiElement element) {
        if (!(element instanceof XmlToken) || !element.isValid()
                || ((XmlToken) element).getTokenType() != XmlTokenType.XML_START_TAG_START
                || !(element.getParent() instanceof XmlTag)) return false;
        XmlTag tag = (XmlTag) element.getParent();
        XmlTag mapper = tag.getParentTag();
        if (mapper == null || mapper.getParentTag() != null || !MapperStatements.isStatement(tag)) return false;
        String id = tag.getAttributeValue("id");
        String namespace = mapper.getAttributeValue("namespace");
        return id != null && !id.isBlank() && namespace != null && !namespace.isBlank()
                && MyBatisSettingsState.getInstance().gutterIconsEnabled
                && !DumbService.isDumb(element.getProject());
    }

    private static void preview(PsiElement anchor) {
        if (!anchor.isValid()) return;
        PsiDocumentManager manager = PsiDocumentManager.getInstance(anchor.getProject());
        var document = manager.getDocument(anchor.getContainingFile());
        if (document != null) manager.commitDocument(document);
        if (isPreviewTarget(anchor)) {
            SqlPreviewDialog.preview((XmlTag) anchor.getParent());
        }
    }
}
