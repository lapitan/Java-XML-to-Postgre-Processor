package org.softmotion.console;

import lombok.extern.slf4j.Slf4j;
import org.softmotion.service.DbService;
import org.softmotion.xml.parser.XmlParserService;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

@Slf4j
public class ConsoleInterface {

    private final XmlParserService xmlParser;
    private final DbService dbService;
    private final Scanner scanner;

    public ConsoleInterface(XmlParserService xmlParser, DbService dbService) {
        this.xmlParser = xmlParser;
        this.dbService = dbService;
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        log.info("Консольный интерфейс запущен.");
        boolean isRunning = true;

        while (isRunning) {
            printMenu();
            String choice = scanner.nextLine().trim();
            if ("0".equals(choice)) {
                isRunning = false;
            } else {
                handleAction(choice);
            }
        }
        log.info("Программа завершена.");
    }

    private void handleAction(String choice) {
        try {
            switch (choice) {
                case "1" -> System.out.println("\nТаблицы в XML: " + xmlParser.getTableNames());
                case "2" -> showDDL();
                case "3" -> handleFullUpdate();
                case "4" -> updateSingleTable();
                case "5" -> showColumnList();
                case "6" -> checkColumnUnique();
                default -> System.out.println("\nНеверная команда.");
            }
        } catch (Exception e) {
            log.error("Ошибка при выполнении команды:", e);
            System.err.println("\nОшибка: " + e.getMessage());
        }
    }

    private void handleFullUpdate() {
        System.out.println("\nЗапуск полной синхронизации...");

        for (String tableName : xmlParser.getTableNames()) {
            syncTableStructure(tableName);
        }

        dbService.update();
        System.out.println("Обновление всех данных завершено.");
    }

    private void syncTableStructure(String tableName) {
        List<Map<String, String>> sampleData = xmlParser.getTableData(tableName);
        if (sampleData != null && !sampleData.isEmpty()) {
            String alterSql = dbService.getDDLChange(tableName, sampleData.getFirst());
            if (!alterSql.isBlank()) {
                log.info("Обнаружены изменения для таблицы {}: \n{}", tableName, alterSql);
                dbService.executeRawSql(alterSql);
                System.out.println("Структура таблицы '" + tableName + "' обновлена.");
            }
        }
    }

    private void showColumnList() {
        System.out.print("Введите имя таблицы: ");
        String name = scanner.nextLine().trim();
        List<String> columns = dbService.getColumnNames(name);
        if (columns.isEmpty()) {
            System.out.println("Таблица не найдена.");
        } else {
            System.out.println("Колонки в БД: " + columns);
        }
    }

    private void checkColumnUnique() {
        System.out.print("Имя таблицы: ");
        String tableName = scanner.nextLine().trim();
        System.out.print("Имя колонки: ");
        String colName = scanner.nextLine().trim();

        boolean isUnique = dbService.isColumnId(tableName, colName);
        System.out.println(isUnique ? "Столбец уникален (PK/Unique)" : "Столбец не уникален");
    }

    private void showDDL() {
        System.out.print("Имя таблицы: ");
        String name = scanner.nextLine().trim();
        System.out.println("\nDDL:\n" + dbService.getTableDDL(name));
    }

    private void updateSingleTable() {
        System.out.print("Имя таблицы: ");
        String name = scanner.nextLine().trim();
        syncTableStructure(name);
        dbService.update(name);
        System.out.println("Таблица '" + name + "' обновлена.");
    }

    private void printMenu() {
        System.out.println("\n--- МЕНЮ УПРАВЛЕНИЯ ---");
        System.out.println("1. Список таблиц XML | 2. Показать DDL | 3. Обновить всё (Smart)");
        System.out.println("4. Обновить таблицу  | 5. Список колонок БД | 6. Проверить уникальность");
        System.out.println("0. Выход");
        System.out.print("Выберите действие: ");
    }
}