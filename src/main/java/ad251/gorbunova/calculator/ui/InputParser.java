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
import ad251.gorbunova.calculator.domain.CostItem;
import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Перетворює текст з форми на перевірені числові значення.
 *
 * @author Анастасія Горбунова
 * @version 1.0
 * @since 2026
 */
public final class InputParser {
    private static final Pattern MONEY =
            Pattern.compile("[0-9]+(?:[.,][0-9]{1,2})?");
    private static final Pattern INTEGER = Pattern.compile("[0-9]+");

    private InputParser() {
    }

    /**
     * Читає суму в гривнях з крапкою або комою.
     *
     * @param text введений текст
     * @return сума в копійках
     * @throws IllegalArgumentException якщо сума неприпустима
     */
    public static long parseMoney(String text) {
        String value = normalize(text);
        if (!MONEY.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Введіть суму з 0–2 дробовими знаками.");
        }
        BigDecimal kop = new BigDecimal(value.replace(',', '.'))
                .movePointRight(2);
        if (kop.compareTo(BigDecimal.valueOf(CostItem.MAX_MONEY_KOP)) > 0) {
            throw new IllegalArgumentException(
                "Сума має бути від 0 до 1000000 грн.");
        }
        return kop.longValueExact();
    }

    /**
     * Читає цілу кількість.
     *
     * @param text введений текст
     * @return кількість одиниць
     * @throws IllegalArgumentException якщо кількість неприпустима
     */
    public static int parseQuantity(String text) {
        return parseInteger(text, 1, CostItem.MAX_QUANTITY,
                "Кількість має бути цілим числом від 1 до 10000.");
    }

    /**
     * Читає відсоток націнки.
     *
     * @param text введений текст без знака відсотка
     * @return відсоток націнки
     * @throws IllegalArgumentException якщо націнка неприпустима
     */
    public static int parseMarkup(String text) {
        String message = "Націнка: від 0 до 200%, крок 5%.";
        int markup = parseInteger(
                text, 0, CalculationInput.MAX_MARKUP, message);
        if (markup % CalculationInput.MARKUP_STEP != 0) {
            throw new IllegalArgumentException(message);
        }
        return markup;
    }

    private static int parseInteger(
            String text, int min, int max, String message) {
        String value = normalize(text);
        if (INTEGER.matcher(value).matches()) {
            try {
                int parsed = Integer.parseInt(value);
                if (parsed >= min && parsed <= max) {
                    return parsed;
                }
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(message, ex);
            }
        }
        throw new IllegalArgumentException(message);
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim();
    }
}