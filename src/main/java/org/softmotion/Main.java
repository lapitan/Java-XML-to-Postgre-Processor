package org.softmotion;

import lombok.extern.slf4j.Slf4j;
import org.softmotion.config.Config;
import org.softmotion.console.ConsoleInterface;
import org.softmotion.service.DbService;
import org.softmotion.xml.parser.XmlParserService;

@Slf4j
public class Main {
    public static void main(String[] args) {
        try {
            XmlParserService xmlParser = new XmlParserService(Config.XML_URL);
            DbService dbService = new DbService(
                    Config.DB_URL, Config.DB_USER, Config.DB_PASS, xmlParser
            );

            ConsoleInterface ui = new ConsoleInterface(xmlParser, dbService);
            ui.start();

        } catch (Exception e) {
            log.error("Ошибка инициализации: {}", e.getMessage());
        }
    }
}
