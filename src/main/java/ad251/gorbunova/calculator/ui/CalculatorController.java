/*
 * Copyright (c) 2026. Anastasiia Gorbunova
 * National University "Odesa Polytechnic"
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ad251.gorbunova.calculator.ui;

import ad251.gorbunova.calculator.domain.CalculationInput;
import ad251.gorbunova.calculator.domain.CalculationRecord;
import ad251.gorbunova.calculator.domain.CostItem;
import ad251.gorbunova.calculator.io.CsvExporter;
import ad251.gorbunova.calculator.service.BouquetCalculator;
import ad251.gorbunova.calculator.service.CalculationHistory;
import java.io.File;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/**
 * Координує сценарії калькулятора на потоці JavaFX.
 *
 * @author Анастасія Горбунова
 * @version 1.0
 * @since 2026
 */
public final class CalculatorController {
    private static final DateTimeFormatter DATE = DateTimeFormatter
            .ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
    private final BouquetCalculator calculator;
    private final CalculationHistory history;
    private final CsvExporter exporter;
    private int exportedCount;
    private boolean exporting;

    @FXML private TextField nameField;
    @FXML private TextField quantityField;
    @FXML private TextField unitCostField;
    @FXML private TextField packagingField;
    @FXML private ComboBox<Integer> markupBox;
    @FXML private TableView<CostItem> itemsTable;
    @FXML private TableView<CalculationRecord> historyTable;
    @FXML private Label resultLabel;
    @FXML private Label statusLabel;
    @FXML private Button exportButton;
    @FXML private Button detailsButton;
    @FXML private Button removeButton;
    @FXML private BarChart<String, Number> chart;

    /**
     * Приймає залежності одного вікна калькулятора.
     *
     * @param calculator обчислювач вартості
     * @param history історія сеансу
     * @param exporter експортер CSV
     */
    public CalculatorController(
            BouquetCalculator calculator, CalculationHistory history,
            CsvExporter exporter) {
        this.calculator = Objects.requireNonNull(calculator);
        this.history = Objects.requireNonNull(history);
        this.exporter = Objects.requireNonNull(exporter);
    }

    @FXML
    private void initialize() {
        column(itemsTable, "Назва", 215, CostItem::name);
        column(itemsTable, "Кількість", 95, item -> "" + item.quantity());
        column(itemsTable, "Ціна, грн", 130, item -> money(item.unitCostKop()));
        column(itemsTable, "Сума, грн", 145, item -> money(item.totalKop()));
        column(historyTable, "Дата і час", 150,
                row -> DATE.format(row.createdAt()));
        column(historyTable, "Позицій", 85,
                row -> "" + row.input().items().size());
        addCompositionColumn();
        column(historyTable, "Пакування", 100,
                row -> money(row.input().packagingKop()));
        column(historyTable, "Націнка", 80,
                row -> row.input().markupPercent() + "%");
        column(historyTable, "Матеріали", 124,
                row -> money(row.result().materialsKop()));
        column(historyTable, "Собівартість", 125,
                row -> money(row.result().costKop()));
        column(historyTable, "Прибуток", 120,
                row -> money(row.result().grossProfitKop()));
        column(historyTable, "Маржа", 105, row -> margin(row));
        column(historyTable, "Роздрібна ціна", 135,
                row -> money(row.result().retailKop()));
        for (int i = 0; i <= CalculationInput.MAX_MARKUP;
                i += CalculationInput.MARKUP_STEP) {
            markupBox.getItems().add(i);
        }
        markupBox.setValue(50);
        historyTable.getItems().setAll(history.snapshot());
        detailsButton.disableProperty().bind(
                historyTable.getSelectionModel()
                        .selectedItemProperty().isNull());
        removeButton.disableProperty().bind(
                itemsTable.getSelectionModel().selectedItemProperty().isNull());
        updateExportButton();
    }

    private static <T> void column(TableView<T> table, String title, int width,
            Function<T, String> text) {
        var column = new TableColumn<T, String>(title);
        column.setPrefWidth(width);
        column.setSortable(false);
        column.setReorderable(false);
        column.setCellValueFactory(value -> new ReadOnlyStringWrapper(
                text.apply(value.getValue())));
        table.getColumns().add(column);
    }

    private void addCompositionColumn() {
        var composition = new TableColumn<CalculationRecord, String>(
                "Склад композиції");
        composition.setPrefWidth(320);
        composition.setSortable(false);
        composition.setReorderable(false);
        composition.setCellValueFactory(value -> new ReadOnlyStringWrapper(
                describeComposition(value.getValue(), "; ")));
        composition.setCellFactory(ignored -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTooltip(empty || item == null ? null : new Tooltip(item));
            }
        });
        historyTable.getColumns().add(composition);
    }

    @FXML
    private void addItem() {
        try {
            if (itemsTable.getItems().size() >= CalculationInput.MAX_ITEMS) {
                throw new IllegalArgumentException(
                        "У композиції не більше 100 позицій.");
            }
            var item = new CostItem(nameField.getText(),
                    InputParser.parseQuantity(quantityField.getText()),
                    InputParser.parseMoney(unitCostField.getText()));
            itemsTable.getItems().add(item);
            clearItem();
            message("Позицію додано.", false);
        } catch (IllegalArgumentException ex) {
            message(ex.getMessage(), true);
        }
    }

    @FXML
    private void removeItem() {
        int index = itemsTable.getSelectionModel().getSelectedIndex();
        if (index >= 0) {
            itemsTable.getItems().remove(index);
            message("Позицію видалено.", false);
        }
    }

    @FXML
    private void clearItem() {
        nameField.clear();
        quantityField.clear();
        unitCostField.clear();
    }

    @FXML
    private void clearInput() {
        clearItem();
        itemsTable.getItems().clear();
        packagingField.setText("0");
        markupBox.setValue(50);
        message("Введення очищено. Історію збережено в сеансі.", false);
    }

    @FXML
    private void calculate() {
        try {
            if (!nameField.getText().isEmpty()
                    || !quantityField.getText().isEmpty()
                    || !unitCostField.getText().isEmpty()) {
                throw new IllegalArgumentException(
                        "Додайте або очистьте незавершену позицію.");
            }
            var input = new CalculationInput(itemsTable.getItems(),
                    InputParser.parseMoney(packagingField.getText()),
                    markupBox.getValue());
            var row = new CalculationRecord(
                    UUID.randomUUID(), Instant.now(), input,
                    calculator.calculate(input));
            history.append(row);
            historyTable.getItems().add(row);
            historyTable.scrollTo(row);
            showResult(row);
            updateExportButton();
            message("Розрахунок додано до історії.", false);
        } catch (IllegalArgumentException ex) {
            message(ex.getMessage(), true);
        } catch (ArithmeticException ex) {
            message("Сума перевищує межі обчислення.", true);
        }
    }

    private void showResult(CalculationRecord row) {
        var result = row.result();
        resultLabel.setText("Собівартість: " + money(result.costKop())
                + " грн   |   Валовий прибуток: "
                + money(result.grossProfitKop())
                + " грн\nРоздрібна ціна: " + money(result.retailKop())
                + " грн   |   Маржа: " + margin(row));
        var bars = new XYChart.Series<String, Number>();
        bars.getData().add(bar("Матеріали", result.materialsKop()));
        bars.getData().add(bar("Пакування", row.input().packagingKop()));
        bars.getData().add(bar("Прибуток", result.grossProfitKop()));
        chart.getData().setAll(java.util.List.of(bars));
    }

    private static XYChart.Data<String, Number> bar(String label, long kop) {
        return new XYChart.Data<>(label, BigDecimal.valueOf(kop, 2));
    }

    @FXML
    private void showDetails() {
        var row = historyTable.getSelectionModel().getSelectedItem();
        if (row == null) {
            return;
        }
        String lines = describeComposition(row, "\n");
        var alert = dialog(
                Alert.AlertType.INFORMATION, "Повний склад композиції",
                DATE.format(row.createdAt()) + " (місцевий час)");
        var body = new TextArea(lines);
        body.setWrapText(true);
        body.setEditable(false);
        alert.getDialogPane().setContent(body);
        alert.getButtonTypes().setAll(
                new ButtonType("Закрити", ButtonBar.ButtonData.OK_DONE));
        alert.showAndWait();
    }

    private static String describeComposition(
            CalculationRecord row, String separator) {
        return row.input().items().stream()
                .map(item -> item.name() + " — " + item.quantity() + " × "
                        + money(item.unitCostKop()) + " грн")
                .collect(Collectors.joining(separator));
    }

    @FXML
    private void exportHistory() {
        if (exporting || historyTable.getItems().isEmpty()) {
            return;
        }
        var chooser = new FileChooser();
        chooser.setTitle("Зберегти історію розрахунків");
        chooser.setInitialFileName("rozrakhunky.csv");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = chooser.showSaveDialog(owner());
        if (file == null || (file.exists() && !confirm(
                "Замінити наявний файл?",
                "Попередній вміст вибраного файлу буде замінено.",
                "Замінити"))) {
            return;
        }
        var snapshot = history.snapshot();
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws java.io.IOException {
                exporter.export(file.toPath(), snapshot);
                return null;
            }
        };
        exporting = true;
        updateExportButton();
        message("Запис історії…", false);
        task.setOnSucceeded(event -> {
            exportedCount = snapshot.size();
            finishExport("Збережено записів: " + exportedCount + ".", false);
        });
        task.setOnFailed(event -> finishExport(
                "Не вдалося записати CSV. Перевірте файл та права доступу.",
                true));
        Thread worker = new Thread(task, "fcc-csv-export");
        worker.setDaemon(true);
        worker.start();
    }

    private void finishExport(String text, boolean error) {
        exporting = false;
        updateExportButton();
        message(text, error);
    }

    private void updateExportButton() {
        exportButton.setDisable(exporting || historyTable.getItems().isEmpty());
    }

    /**
     * Перевіряє, чи можна закрити вікно без втрати незбереженої історії.
     *
     * @return дозвіл на закриття
     */
    public boolean confirmClose() {
        if (exporting) {
            message("Дочекайтеся завершення запису CSV.", false);
            return false;
        }
        return historyTable.getItems().size() == exportedCount || confirm(
                "Є неекспортовані розрахунки",
                "Історія зникне після закриття вікна.",
                "Закрити без експорту");
    }

    private boolean confirm(String heading, String text, String action) {
        var alert = dialog(Alert.AlertType.CONFIRMATION, heading, text);
        var yes = new ButtonType(action, ButtonBar.ButtonData.OTHER);
        var cancel = new ButtonType(
                "Скасувати", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(cancel, yes);
        return alert.showAndWait().filter(yes::equals).isPresent();
    }

    private Alert dialog(Alert.AlertType type, String heading, String text) {
        var alert = new Alert(type);
        alert.initOwner(owner());
        alert.setTitle("Калькулятор композиції");
        alert.setHeaderText(heading);
        alert.setContentText(text);
        return alert;
    }

    private Window owner() {
        return statusLabel.getScene().getWindow();
    }

    private void message(String text, boolean error) {
        statusLabel.setText(text);
        statusLabel.pseudoClassStateChanged(
                javafx.css.PseudoClass.getPseudoClass("error"), error);
    }

    private static String money(long kop) {
        return BigDecimal.valueOf(kop, 2).toPlainString().replace('.', ',');
    }

    private static String margin(CalculationRecord row) {
        return row.result().marginPercent()
                .map(v -> v.toPlainString().replace('.', ',') + "%")
                .orElse("не визначено");
    }
}