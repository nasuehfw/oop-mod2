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

import ad251.gorbunova.calculator.io.CsvExporter;
import ad251.gorbunova.calculator.service.BouquetCalculator;
import ad251.gorbunova.calculator.service.CalculationHistory;
import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Запускає автономне вікно калькулятора.
 *
 * @author Анастасія Горбунова
 * @version 1.0
 * @since 2026
 */
public final class CalculatorApplication extends Application {
    private static final double INITIAL_WIDTH = 1160;
    private static final double INITIAL_HEIGHT = 850;
    private static final double MIN_WIDTH = 620;
    private static final double MIN_HEIGHT = 480;
    private static final double SCREEN_MARGIN = 12;

    /** Створює автономний застосунок. */
    public CalculatorApplication() {
    }

    /**
     * Завантажує представлення на потоці JavaFX з контролером одного вікна.
     *
     * @param controller контролер із залежностями поточного сеансу
     * @return кореневий вузол із локальним стилем
     * @throws IOException якщо представлення не завантажено
     */
    public static Parent loadView(CalculatorController controller)
            throws IOException {
        FXMLLoader loader = new FXMLLoader(CalculatorApplication.class
                .getResource("calculator.fxml"));
        loader.setControllerFactory(type -> type.cast(controller));
        return loader.load();
    }

    /**
     * Показує вікно та перевіряє стан історії перед закриттям.
     *
     * @param stage основне вікно
     * @throws IOException якщо представлення не завантажено
     */
    @Override
    public void start(Stage stage) throws IOException {
        var controller = new CalculatorController(new BouquetCalculator(),
                new CalculationHistory(), new CsvExporter());
        showWindow(stage, controller);
    }

    /**
     * Відкриває окреме вікно на потоці JavaFX з контролером поточного сеансу.
     * Власника й модальність, якщо потрібні, задають до виклику. Розміри
     * в логічних пікселях обмежено робочою областю монітора власника.
     *
     * @param stage нове вікно, яке ще не показано
     * @param controller контролер із залежностями цього вікна
     * @throws IOException якщо представлення не завантажено
     */
    public static void showWindow(Stage stage, CalculatorController controller)
            throws IOException {
        stage.setTitle("Калькулятор вартості квіткової композиції");
        stage.setScene(new Scene(loadView(controller)));
        Rectangle2D area = screenFor(stage.getOwner()).getVisualBounds();
        double width = fit(INITIAL_WIDTH, area.getWidth());
        double height = fit(INITIAL_HEIGHT, area.getHeight());
        stage.setMinWidth(Math.min(MIN_WIDTH, width));
        stage.setMinHeight(Math.min(MIN_HEIGHT, height));
        stage.setWidth(width);
        stage.setHeight(height);
        stage.setX(area.getMinX() + (area.getWidth() - width) / 2);
        stage.setY(area.getMinY() + (area.getHeight() - height) / 2);
        stage.setOnCloseRequest(event -> {
            if (!controller.confirmClose()) {
                event.consume();
            }
        });
        stage.show();
    }

    private static Screen screenFor(Window owner) {
        if (owner != null && owner.isShowing()) {
            double x = owner.getX() + owner.getWidth() / 2;
            double y = owner.getY() + owner.getHeight() / 2;
            var screens = Screen.getScreensForRectangle(x, y, 1, 1);
            if (!screens.isEmpty()) {
                return screens.get(0);
            }
        }
        return Screen.getPrimary();
    }

    private static double fit(double preferred, double available) {
        return Math.min(preferred, available > 2 * SCREEN_MARGIN
                ? available - 2 * SCREEN_MARGIN : available);
    }

    /**
     * Передає керування середовищу JavaFX.
     *
     * @param args аргументи запуску
     */
    public static void main(String[] args) {
        launch(args);
    }
}