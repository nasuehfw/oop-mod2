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

package ad251.gorbunova.calculator;

import ad251.gorbunova.calculator.domain.CalculationInput;
import ad251.gorbunova.calculator.domain.CalculationRecord;
import ad251.gorbunova.calculator.domain.CostItem;
import ad251.gorbunova.calculator.io.CsvExporter;
import ad251.gorbunova.calculator.service.BouquetCalculator;
import ad251.gorbunova.calculator.service.CalculationHistory;
import ad251.gorbunova.calculator.ui.InputParser;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Перевіряє розрахунок, валідацію, історію та експорт CSV.
 *
 * @author Анастасія Горбунова
 * @version 1.0
 */
final class CalculatorTest {
    private final BouquetCalculator calculator = new BouquetCalculator();

    @Test
    void t01ReferenceExample() {
        var input = new CalculationInput(List.of(
                new CostItem("Троянда", 10, 5000),
                new CostItem("Хризантема", 5, 4000)), 10000, 50);
        var result = calculator.calculate(input);
        assertEquals(70000, result.materialsKop());
        assertEquals(80000, result.costKop());
        assertEquals(120000, result.retailKop());
        assertEquals(40000, result.grossProfitKop());
        assertEquals(
                new BigDecimal("33.33"), result.marginPercent().orElseThrow());
    }

    @Test
    void t02RoundsHalfUpOnce() {
        assertEquals(2, calculator.calculate(input(1, 50)).retailKop());
        var two = new CalculationInput(List.of(new CostItem("А", 1, 1),
                new CostItem("Б", 1, 1)), 0, 50);
        assertEquals(3, calculator.calculate(two).retailKop());
    }

    @Test
    void t03ZeroMarkup() {
        var result = calculator.calculate(input(150, 0));
        assertEquals(result.costKop(), result.retailKop());
        assertEquals(0, result.grossProfitKop());
        assertEquals(
                new BigDecimal("0.00"), result.marginPercent().orElseThrow());
    }

    @Test
    void t04ZeroRetail() {
        var result = calculator.calculate(input(0, 50));
        assertEquals(0, result.retailKop());
        assertTrue(result.marginPercent().isEmpty());
    }

    @Test
    void t05RejectsInvalidItem() {
        assertThrows(IllegalArgumentException.class,
                () -> new CostItem("А", 1, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new CostItem("А", 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new CostItem(" ", 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new CostItem("а".repeat(101), 1, 1));
    }

    @Test
    void t06RejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class,
                () -> new CalculationInput(List.of(), 0, 50));
        assertThrows(IllegalArgumentException.class, () -> input(1, 11));
        assertThrows(IllegalArgumentException.class, () -> input(1, 205));
        assertThrows(IllegalArgumentException.class,
                () -> new CalculationInput(input(1, 50).items(), -1, 50));
    }

    @Test
    void t07ValidatesTextFormats() {
        assertEquals(1200, InputParser.parseMoney("12"));
        assertEquals(1250, InputParser.parseMoney(" 12,50 "));
        assertEquals(1250, InputParser.parseMoney("12.50"));
        for (String bad : List.of(
                "", "abc", "1.234", "1,2.3", "1e2", "-1", "NaN",
                "Infinity", "1000000.01", "1 000")) {
            assertThrows(IllegalArgumentException.class,
                    () -> InputParser.parseMoney(bad), bad);
        }
        for (String bad : List.of("0", "1.5", "10001", "999999999999999999")) {
            assertThrows(IllegalArgumentException.class,
                    () -> InputParser.parseQuantity(bad));
        }
        assertEquals(200, InputParser.parseMarkup("200"));
        assertThrows(IllegalArgumentException.class,
                () -> InputParser.parseMarkup("7"));
    }

    @Test
    void t08CopiesInputItems() {
        var items = new ArrayList<>(input(1, 50).items());
        var input = new CalculationInput(items, 0, 50);
        var record = record(input);
        items.clear();
        assertEquals(1, record.input().items().size());
        assertThrows(UnsupportedOperationException.class,
                () -> input.items().clear());
    }

    @Test
    void t09PreservesRepeatedCalculationsInOrder() {
        var history = new CalculationHistory();
        var input = input(1, 50);
        var first = record(input);
        var second = record(input);
        history.append(first);
        var snapshot = history.snapshot();
        history.append(second);
        assertEquals(List.of(first), snapshot);
        assertEquals(List.of(first, second), history.snapshot());
        assertNotEquals(first.id(), second.id());
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
    }

    @Test
    void t10WritesEscapedUtf8AndNeutralizesFormula(@TempDir Path folder)
            throws IOException {
        var row = record(new CalculationInput(List.of(
                new CostItem("=Троянда; \"біла\"\nгілка", 1, 0),
                new CostItem("+Лист", 2, 0)), 0, 0));
        Path destination = folder.resolve("історія.csv");
        Files.writeString(destination, "старі дані");
        new CsvExporter().export(destination, List.of(row));
        String header =
            "id;created_at;items;packaging_uah;markup_percent;materials_uah;"
            + "cost_uah;gross_profit_uah;margin_percent;retail_uah\r\n";
        String data = row.id()
            + ";2026-12-01T12:30:00Z;\"'=Троянда; \"\"біла\"\"\n" +
            "гілка × 1 @ 0.00\n'+Лист × 2 @ 0.00\";0.00;0;0.00;0.00;0.00;;0.00\r\n";
        assertEquals(header + data, Files.readString(destination));
    }

    @Test
    void t11RejectsInvalidExportPaths(@TempDir Path folder) throws IOException {
        var exporter = new CsvExporter();
        var rows = List.of(record(input(1, 50)));
        Files.writeString(folder.resolve("existing"), "keep");
        assertThrows(IOException.class, () -> exporter.export(folder, rows));
        assertThrows(IOException.class,
                () -> exporter.export(folder.resolve("missing/out"), rows));
        assertEquals("keep", Files.readString(folder.resolve("existing")));
        try (var files = Files.list(folder)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void t12ComputesUpperBoundsExactly() {
        var item = new CostItem("А".repeat(100), 10000, 100000000);
        var result = calculator.calculate(new CalculationInput(
                Collections.nCopies(100, item), 100000000, 200));
        assertEquals(100_000_100_000_000L, result.costKop());
        assertEquals(300_000_300_000_000L, result.retailKop());
        assertThrows(IllegalArgumentException.class,
                () -> new CalculationInput(
                        Collections.nCopies(101, item), 0, 50));
    }

    private CalculationRecord record(CalculationInput input) {
        return new CalculationRecord(
                UUID.randomUUID(), Instant.parse("2026-12-01T12:30:00Z"),
                input, calculator.calculate(input));
    }

    private static CalculationInput input(long cost, int markup) {
        return new CalculationInput(
                List.of(new CostItem("Троянда", 1, cost)), 0, markup);
    }
}