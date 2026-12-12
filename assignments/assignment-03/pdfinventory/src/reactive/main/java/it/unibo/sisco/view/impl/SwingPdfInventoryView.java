package it.unibo.sisco.view.impl;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.File;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.PublishSubject;

import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.util.SystemFileChooser;
import it.unibo.sisco.model.api.PdfInfo;
import it.unibo.sisco.view.api.PdfInventoryView;

/**
 * Swing implementation of the PDF inventory view.
 *
 * @author Enrico Bartocetti
 */
public class SwingPdfInventoryView implements PdfInventoryView {

    private static final int DEFAULT_WIDTH = 700;
    private static final int DEFAULT_HEIGHT = 450;
    private static final int TABLE_ROW_HEIGHT = 24;
    private static final int NAME_COLUMN_WIDTH = 250;
    private static final int PATH_COLUMN_WIDTH = 500;
    private static final int PAGES_COLUMN_WIDTH = 60;
    private static final int PAGES_COLUMN_MAX_WIDTH = 120;

    private final PublishSubject<File> startRequests = PublishSubject.create();
    private final PublishSubject<Object> stopRequests = PublishSubject.create();

    private final JFrame frame = new JFrame("PDF Inventory");
    private final JTextField pathField = new JTextField();
    private final JButton browseButton = new JButton("Browse...");
    private final JButton startButton = new JButton("Start");
    private final JButton stopButton = new JButton("Stop");
    private final DefaultTableModel tableModel = new DefaultTableModel(new Object[] {"File Name", "Path", "Pages"}, 0);
    private final JTable table = new JTable(tableModel);
    private final JLabel counterLabel = new JLabel();

    private File selectedDirectory;

    static {
        FlatLightLaf.setup();
    }

    /**
     * Creates and shows the Swing inventory window.
     */
    public SwingPdfInventoryView() {
        this.pathField.setEditable(false);
        this.startButton.setEnabled(false);
        this.stopButton.setEnabled(false);

        // Path bar
        final JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.X_AXIS));
        topPanel.add(this.pathField);
        topPanel.add(this.browseButton);
        topPanel.add(this.startButton);
        topPanel.add(this.stopButton);
        topPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, this.pathField.getPreferredSize().height));

        // Table view
        this.table.setEnabled(false);
        final JScrollPane scrollPane = new JScrollPane(this.table);

        // Table settings
        this.table.setRowHeight(TABLE_ROW_HEIGHT);
        this.table.setShowHorizontalLines(true);
        this.table.getTableHeader().setResizingAllowed(true);
        this.table.getTableHeader().setReorderingAllowed(true);
        this.table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        final TableColumnModel columns = this.table.getColumnModel();
        final TableColumn nameColumn = columns.getColumn(0);
        nameColumn.setPreferredWidth(NAME_COLUMN_WIDTH);
        final TableColumn pathColumn = columns.getColumn(1);
        pathColumn.setPreferredWidth(PATH_COLUMN_WIDTH);
        final TableColumn pagesColumn = columns.getColumn(2);
        pagesColumn.setPreferredWidth(PAGES_COLUMN_WIDTH);
        pagesColumn.setMaxWidth(PAGES_COLUMN_MAX_WIDTH);

        // Main Window
        final JPanel mainPanel = new JPanel(new BorderLayout());
        this.counterLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        this.updateCounter();
        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(this.counterLabel, BorderLayout.SOUTH);

        this.browseButton.addActionListener(e -> {
            final SystemFileChooser chooser = new SystemFileChooser();
            chooser.setFileSelectionMode(SystemFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this.frame) == SystemFileChooser.APPROVE_OPTION) {
                this.selectedDirectory = chooser.getSelectedFile();
                this.pathField.setText(this.selectedDirectory.getAbsolutePath());
                this.startButton.setEnabled(true);
            }
        });

        this.startButton.addActionListener(e -> this.startRequests.onNext(this.selectedDirectory));
        this.stopButton.addActionListener(e -> this.stopRequests.onNext(new Object()));

        this.frame.setContentPane(mainPanel);
        this.frame.setSize(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        this.frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.frame.setLocationRelativeTo(null);
        this.frame.setVisible(true);
    }

    /**
     * Gets directory selections made in the start-search action.
     *
     * @return the start-search request observable
     */
    @Override
    public Observable<File> getStartRequests() {
        return this.startRequests.hide();
    }

    /**
     * Gets stop-search button requests.
     *
     * @return the stop-search request observable
     */
    @Override
    public Observable<Object> getStopRequests() {
        return this.stopRequests.hide();
    }

    /**
     * Clears the displayed inventory table on the Swing event dispatch thread.
     */
    @Override
    public void resetView() {
        runOnEdt(() -> {
            this.tableModel.setRowCount(0);
            this.updateCounter();
        });
    }

    /**
     * Adds one PDF item to the inventory table.
     *
     * @param info information about the PDF file
     */
    @Override
    public void addPdfItem(final PdfInfo info) {
        runOnEdt(() -> {
            this.addPdfTableRow(info);
            this.updateCounter();
        });
    }

    /**
     * Adds a batch of PDF items to the inventory table.
     *
     * @param items PDF information to display
     */
    @Override
    public void addPdfItems(final List<PdfInfo> items) {
        runOnEdt(() -> {
            items.forEach(this::addPdfTableRow);
            this.updateCounter();
        });
    }

    /**
     * Disables search controls and enables the stop button.
     */
    @Override
    public void notifyStarted() {
        runOnEdt(() -> {
            this.browseButton.setEnabled(false);
            this.startButton.setEnabled(false);
            this.stopButton.setEnabled(true);
        });
    }

    /**
     * Re-enables available controls after a search finishes.
     */
    @Override
    public void notifyCompleted() {
        runOnEdt(() -> {
            this.browseButton.setEnabled(true);
            this.startButton.setEnabled(selectedDirectory != null);
            this.stopButton.setEnabled(false);
        });
    }

    /**
     * Re-enables available controls after a search is stopped.
     */
    @Override
    public void notifyStopped() {
        this.notifyCompleted();
    }

    /**
     * Displays an error dialog.
     *
     * @param errorMessage the error message to display
     */
    @Override
    public void showError(final String errorMessage) {
        runOnEdt(() -> JOptionPane.showMessageDialog(this.frame, errorMessage, "Error", JOptionPane.ERROR_MESSAGE));
    }

    private static void runOnEdt(final Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }

    private void addPdfTableRow(final PdfInfo info) {
        this.tableModel.addRow(new Object[] {
            info.fileName(), info.filePath().toString(), info.pageCount(),
        });
    }

    private void updateCounter() {
        this.counterLabel.setText("PDF found: " + this.tableModel.getRowCount());
    }
}
