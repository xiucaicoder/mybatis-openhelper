package org.mybatis.openhelper.testing;

import com.intellij.psi.xml.XmlFile;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;

import javax.swing.*;
import java.util.Map;

import static org.mybatis.openhelper.testing.ParameterizedSqlTester.*;

public class SqlPreviewDialogTest extends LightJavaCodeInsightFixtureTestCase {
    private SqlPreviewDialog dialog;

    private void open(String xml) {
        XmlFile file = (XmlFile) myFixture.configureByText("Orders.xml",
                "<mapper namespace='demo.Orders'>" + xml + "</mapper>");
        var tag = file.getRootTag().getSubTags()[0];
        Map<String, Object> values = Map.of("id", 23, "name", "Test");
        dialog = new SqlPreviewDialog(tag, evaluateAndRender(tag, values), formatBindingsForSqlLab(tag, values));
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            if (dialog != null) dialog.close(1);
        } finally {
            super.tearDown();
        }
    }

    public void testRenderedInsertFirstWithOptionalDetailsAndEditedValues() {
        open("<insert id='add'>INSERT INTO orders (order_id, customer_name, delivery_address, special_instructions) "
                + "VALUES (#{id,jdbcType=BIGINT}, #{name}, 'a long delivery address', 'leave at door')</insert>");
        JTextArea sql = dialog.output;
        assertTrue(sql.getLineWrap());
        assertTrue(sql.getWrapStyleWord());
        assertEquals(0, sql.getCaretPosition());
        String initial = sql.getText();
        assertTrue(initial, initial.startsWith("INSERT INTO orders"));
        assertTrue(initial, initial.contains("VALUES (23, 'Test'"));
        assertFalse(initial.contains("Prepared SQL"));
        dialog.details.doClick(0);
        assertTrue(sql.getText().contains("Prepared SQL"));
        dialog.details.doClick(0);
        assertEquals(initial, sql.getText());
        dialog.edit.doClick(0);
        assertFalse(dialog.isOKActionEnabled());
        dialog.parameters.setText("id = 42\nname = 'Alex'");
        dialog.edit.doClick(0);
        assertTrue(dialog.isOKActionEnabled());
        assertTrue(sql.getText(), sql.getText().contains("VALUES (42, 'Alex'"));
    }

    public void testMalformedBindingsCannotCopyStalePreview() {
        open("<select id='find'>SELECT * FROM orders WHERE id = #{id}</select>");
        dialog.edit.doClick(0);
        dialog.parameters.setText("broken");
        dialog.edit.doClick(0);
        assertFalse(dialog.isOKActionEnabled());
        dialog.parameters.setText("id = 8");
        dialog.edit.doClick(0);
        assertTrue(dialog.isOKActionEnabled());
        assertTrue(dialog.output.getText().contains("id = 8"));
    }

    public void testEmptyBranchIsNotCopyable() {
        open("<select id='find'><if test='id == null'>SELECT 1</if></select>");
        assertFalse(dialog.isOKActionEnabled());
        assertTrue(dialog.output.getText().contains("No SQL"));
    }
}
