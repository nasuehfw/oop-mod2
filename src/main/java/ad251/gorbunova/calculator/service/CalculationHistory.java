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

package ad251.gorbunova.calculator.service;

import ad251.gorbunova.calculator.domain.CalculationRecord;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Зберігає історію одного сеансу; доступ здійснює потік-власник.
 *
 * @author Анастасія Горбунова
 * @version 1.0
 * @since 2026
 */
public final class CalculationHistory {
    private final List<CalculationRecord> records = new ArrayList<>();

    /** Створює порожню історію. */
    public CalculationHistory() {
    }

    /**
     * Додає завершений розрахунок.
     *
     * @param record запис розрахунку
     */
    public void append(CalculationRecord record) {
        records.add(Objects.requireNonNull(record));
    }

    /**
     * Створює незмінну копію історії в порядку додавання.
     *
     * @return знімок записів
     */
    public List<CalculationRecord> snapshot() {
        return List.copyOf(records);
    }
}