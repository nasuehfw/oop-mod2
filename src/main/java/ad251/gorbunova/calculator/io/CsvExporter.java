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

package ad251.gorbunova.calculator.io;

import ad251.gorbunova.calculator.domain.CalculationRecord;
import ad251.gorbunova.calculator.domain.CostItem;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

/**
 * Експортує знімок історії у CSV UTF-8.
 *
 * @author Анастасія Горбунова
 * @version 1.0
 * @since 2026
 */
public final class CsvExporter {
    private static final String HEADER =
            "id;created_at;items;packaging_uah;markup_percent;"
            +
            "materials_uah;cost_uah;gross_profit_uah;margin_percent;retail_uah";

    /** Створює експортер історії. */
    public CsvExporter() {
    }

    /**
     * Записує історію через тимчасовий файл поряд із цільовим.
     *
     * @param target цільовий файл, заміну якого вже дозволено
     * @param records незмінний знімок історії
     * @throws IOException якщо дані не вдалося записати
     */
    public void export(Path target, List<CalculationRecord> records)
            throws IOException {
        Path file = target.toAbsolutePath();
        if (Files.isDirectory(file)) {
            throw new IOException("Ціль експорту є каталогом.");
        }
        Path temp = Files.createTempFile(file.getParent(), ".fcc-", ".tmp");
        try {
            try (BufferedWriter out = Files.newBufferedWriter(
                    temp, StandardCharsets.UTF_8)) {
                out.write(HEADER);
                out.write("\r\n");
                for (CalculationRecord record : records) {
                    out.write(row(record));
                    out.write("\r\n");
                }
            }
            try {
                Files.move(temp, file, ATOMIC_MOVE, REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, file, REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException ex) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException cleanup) {
                ex.addSuppressed(cleanup);
            }
            throw ex;
        }
    }

    private static String row(CalculationRecord record) {
        var input = record.input();
        var result = record.result();
        String items = input.items().stream().map(CsvExporter::describe)
                .collect(Collectors.joining("\n"));
        return String.join(";", record.id().toString(),
                record.createdAt().toString(),
                quote(items), money(input.packagingKop()),
                Integer.toString(input.markupPercent()),
                money(result.materialsKop()),
                money(result.costKop()), money(result.grossProfitKop()),
                result.marginPercent().map(BigDecimal::toPlainString)
                        .orElse(""),
                money(result.retailKop()));
    }

    private static String describe(CostItem item) {
        String name = item.name();
        String first = name.stripLeading();
        if (!first.isEmpty() && "=+-@＝＋－＠".indexOf(first.charAt(0)) >= 0) {
            name = "'" + name;
        }
        return name + " × " + item.quantity() + " @ "
                + money(item.unitCostKop());
    }

    private static String quote(String value) {
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    private static String money(long kop) {
        return BigDecimal.valueOf(kop, 2).toPlainString();
    }
}