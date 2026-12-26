package org.mybatis.openhelper.testing;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.psi.SmartPointerManager;
import com.intellij.psi.SmartPsiElementPointer;
import com.intellij.psi.xml.XmlTag;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextArea;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;

import static org.mybatis.openhelper.testing.ParameterizedSqlTester.*;

/** The gutter shows the rendered statement first. SQL Lab remains a separate tool. */
public final class SqlPreviewDialog extends DialogWrapper {
    private final SmartPsiElementPointer<XmlTag> statement;
    final JBTextArea output = new JBTextArea(12, 72);
    final JBTextArea parameters = new JBTextArea(5, 72);
    private final JBScrollPane editor = new JBScrollPane(parameters);
    final JButton edit = new JButton("Edit Parameters");
    final JToggleButton details = new JToggleButton("Details");
    private TestPreviewResult result;

    public static void preview(XmlTag tag) {
        var bindings = buildDefaultBindings(tag);
        var result = evaluateAndRender(tag, bindings);
        var project = tag.getProject();
        project.putUserData(TestParameterizedSqlIntention.LAST_TEST_RESULT_KEY, result);
        var app = ApplicationManager.getApplication();
        if (!app.isUnitTestMode() && !app.isHeadlessEnvironment()) {
            new SqlPreviewDialog(tag, result, formatBindingsForSqlLab(tag, bindings)).show();
        }
    }

    SqlPreviewDialog(XmlTag tag, TestPreviewResult initial, String bindings) {
        super(tag.getProject(), true);
        statement = SmartPointerManager.getInstance(tag.getProject()).createSmartPsiElementPointer(tag);
        result = initial;
        setTitle("SQL Preview — " + initial.statementId + " (offline, sample values)");
        setOKButtonText("Copy SQL");
        setCancelButtonText("Close");
        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        parameters.setText(bindings);
        parameters.setCaretPosition(0);
        editor.setVisible(false);
        edit.addActionListener(e -> toggleParameters());
        details.addActionListener(e -> render());
        init();
        render();
    }

    @Override
    protected @NotNull JComponent createCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(new JBScrollPane(output), BorderLayout.CENTER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        controls.add(edit);
        controls.add(details);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(controls, BorderLayout.NORTH);
        footer.add(editor, BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private void toggleParameters() {
        boolean editing = !editor.isVisible();
        if (!editing) {
            XmlTag tag = statement.getElement();
            if (tag == null || DumbService.isDumb(tag.getProject())) {
                setErrorText("Statement unavailable. Reopen the preview after indexing.");
                return;
            }
            var warnings = new ArrayList<String>();
            var bindings = parseUserBindingsWithWarnings(parameters.getText(), warnings);
            if (!warnings.isEmpty()) {
                setErrorText(warnings.get(0));
                return;
            }
            result = evaluateAndRender(tag, bindings);
            setErrorText(null);
        }
        editor.setVisible(editing);
        edit.setText(editing ? "Apply" : "Edit Parameters");
        details.setSelected(false);
        details.setEnabled(!editing);
        render();
        if (editing) parameters.requestFocusInWindow();
    }

    private void render() {
        int notes = result.warnings.size() + result.schemaDiagnostics.size();
        details.setText(notes == 0 ? "Details" : "Details (" + notes + ")");
        String sql = result.formattedPreviewSql;
        output.setText(details.isSelected() ? result.formatReport()
                : sql.isBlank() ? "No SQL for these parameters. Check Details." : sql);
        output.setCaretPosition(0);
        setOKActionEnabled(!editor.isVisible() && !sql.isBlank());
    }

    @Override
    protected void doOKAction() {
        CopyPasteManager.getInstance().setContents(new StringSelection(result.formattedPreviewSql));
        super.doOKAction();
    }
}
