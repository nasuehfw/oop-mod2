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

/**
 * Зберігає одну позицію композиції.
 *
 * @param name назва позиції
 * @param quantity кількість одиниць
 * @param unitCostKop закупівельна ціна одиниці в копійках
 * @author Анастасія Горбунова
 * @version 1.0
 * @since 2026
 */
public record CostItem(String name, int quantity, long unitCostKop) {
    /** Найбільша кількість одиниць у позиції. */
    public static final int MAX_QUANTITY = 10_000;
    /** Найбільша допустима закупівельна ціна або вартість пакування. */
    public static final long MAX_MONEY_KOP = 100_000_000L;

    /**
     * Перевіряє та нормалізує позицію.
     *
     * @param name назва позиції
     * @param quantity кількість одиниць
     * @param unitCostKop закупівельна ціна одиниці в копійках
     * @throws IllegalArgumentException якщо дані поза межами
     */
    public CostItem {
        name = name == null ? "" : name.trim();
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 100) {
            throw new IllegalArgumentException(
                "Назва має містити від 1 до 100 символів.");
        }
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException(
                "Кількість має бути від 1 до 10000.");
        }
        if (unitCostKop < 0 || unitCostKop > MAX_MONEY_KOP) {
            throw new IllegalArgumentException(
                "Закупівельна ціна: від 0 до 1000000 грн.");
        }
    }

    /**
     * Обчислює закупівельну вартість позиції.
     *
     * @return вартість у копійках
     */
    public long totalKop() {
        return Math.multiplyExact(unitCostKop, quantity);
    }
}