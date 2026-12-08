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

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Зберігає результат оцінки вартості.
 *
 * @param materialsKop вартість матеріалів у копійках
 * @param costKop собівартість у копійках
 * @param retailKop роздрібна ціна в копійках
 * @param grossProfitKop валовий прибуток у копійках
 * @param marginPercent маржа у відсотках, якщо ціна ненульова
 * @author Анастасія Горбунова
 * @version 1.0
 * @since 2026
 */
public record CalculationResult(long materialsKop, long costKop, long retailKop,
                                long grossProfitKop,
                                Optional<BigDecimal> marginPercent) {
}