package se.kth.awad.librarymongodb.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import se.kth.awad.librarymongodb.Controller.BookDBController;
import se.kth.awad.librarymongodb.model.SearchMode;

class BooksPaneSearchTest {

    /** BooksPane that records alerts instead of opening a modal dialog. */
    private static class RecordingBooksPane extends BooksPane {
        final List<String> alerts = new ArrayList<>();

        @Override
        public void showAlertAndWait(String msg, Alert.AlertType type) {
            alerts.add(msg);
        }
    }

    @BeforeAll
    static void startToolkit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        started.await(10, TimeUnit.SECONDS);
    }

    private static Object field(BooksPane pane, String name) throws Exception {
        Field f = BooksPane.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(pane);
    }

    @Test
    void nonNumericRatingSearchShowsWarningInsteadOfThrowing() throws Exception {
        BookDBController controller = mock(BookDBController.class);
        RecordingBooksPane pane = new RecordingBooksPane();
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                pane.setController(controller);
                TextField searchField = (TextField) field(pane, "searchField");
                @SuppressWarnings("unchecked")
                ComboBox<SearchMode> searchModeBox = (ComboBox<SearchMode>) field(pane, "searchModeBox");
                Button searchButton = (Button) field(pane, "searchButton");
                searchModeBox.setValue(SearchMode.Rating);
                searchField.setText("not-a-number");
                EventHandler<ActionEvent> handler = searchButton.getOnAction();
                handler.handle(new ActionEvent());
            } catch (Throwable t) {
                thrown.set(t);
            } finally {
                done.countDown();
            }
        });
        assertEquals(true, done.await(15, TimeUnit.SECONDS), "search handler did not finish");

        assertNull(thrown.get(), "search handler threw " + thrown.get());
        assertEquals(1, pane.alerts.size(), "expected a warning alert");
        verify(controller, never()).onSearchSelected(any(), any());
    }
}
