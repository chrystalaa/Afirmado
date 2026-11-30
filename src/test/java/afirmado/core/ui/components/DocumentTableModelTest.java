package afirmado.core.ui.components;

import afirmado.core.document.Document;
import afirmado.core.document.StoredDocument;
import afirmado.ui.components.documents.DocumentTableModel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class DocumentTableModelTest {
    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 11, 29, 10, 30);

    private DocumentTableModel model;

    @BeforeEach
    void setUp() {
        model = new DocumentTableModel();
    }

    private static StoredDocument unsigned(long id) {
        return new StoredDocument(id, new Document(new byte[]{1, 2, 3}, null, CREATED));
    }

    private static StoredDocument signed(long id) {
        return new StoredDocument(id, new Document(new byte[]{1, 2, 3, 4, 5}, new byte[]{9}, CREATED));
    }

    @Test
    void startsEmpty() {
        assertEquals(0, model.getRowCount());
        assertEquals(4, model.getColumnCount());
    }

    @Test
    void hasOneRowPerDocument() {
        model.setDocuments(List.of(unsigned(1), signed(2)));

        assertEquals(2, model.getRowCount());
    }

    @Test
    void showsIdStatusSizeAndCreatedTime() {
        model.setDocuments(List.of(unsigned(1), signed(2)));

        assertEquals(1L, (long) model.getValueAt(0, 0));
        assertEquals("Ready for signing", model.getValueAt(0, 1));
        assertEquals(3L, (long) model.getValueAt(0, 2));
        assertEquals("2026-11-29 10:30", model.getValueAt(0, 3));

        assertEquals("Ready for verification", model.getValueAt(1, 1));
        assertEquals(5L, (long) model.getValueAt(1, 2));
    }

    @Test
    void replacesRowsWhenDocumentsChange() {
        model.setDocuments(List.of(unsigned(1), unsigned(2)));
        model.setDocuments(List.of(signed(3)));

        assertEquals(1, model.getRowCount());
        assertEquals(3L, (long) model.getValueAt(0, 0));
    }

    @Test
    void returnsTheDocumentAtARow() {
        StoredDocument second = signed(2);
        model.setDocuments(List.of(unsigned(1), second));

        assertSame(second, model.getDocumentAt(1));
    }
}