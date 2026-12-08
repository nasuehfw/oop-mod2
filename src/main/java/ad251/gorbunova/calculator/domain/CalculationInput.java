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

package ad251.gorbunova.calculator.domain;

import java.util.List;

/**
 * Зберігає незмінний знімок вхідних даних.
 *
 * @param items склад композиції
 * @param packagingKop вартість пакування в копійках
 * @param markupPercent відсоток націнки
 * @author Анастасія Горбунова
 * @version 1.0
 * @since 2026
 */
public record CalculationInput(List<CostItem> items, long packagingKop,
        int markupPercent) {
    /** Найбільша кількість позицій. */
    public static final int MAX_ITEMS = 100;
    /** Найбільша націнка у відсотках. */
    public static final int MAX_MARKUP = 200;
    /** Крок націнки. */
    public static final int MARKUP_STEP = 5;

    /**
     * Перевіряє дані та копіює склад.
     *
     * @param items склад композиції
     * @param packagingKop вартість пакування в копійках
     * @param markupPercent відсоток націнки
     * @throws IllegalArgumentException якщо вхідні дані неприпустимі
     */
    public CalculationInput {
        if (items == null || items.isEmpty() || items.size() > MAX_ITEMS
                || items.stream().anyMatch(item -> item == null)) {
            throw new IllegalArgumentException(
                "Додайте від 1 до 100 коректних позицій.");
        }
        if (packagingKop < 0 || packagingKop > CostItem.MAX_MONEY_KOP) {
            throw new IllegalArgumentException(
                "Вартість пакування: від 0 до 1000000 грн.");
        }
        if (markupPercent < 0 || markupPercent > MAX_MARKUP
                || markupPercent % MARKUP_STEP != 0) {
            throw new IllegalArgumentException(
                "Націнка: від 0 до 200%, крок 5%.");
        }
        items = List.copyOf(items);
    }
}