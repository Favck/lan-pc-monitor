package server.view;

import java.util.Map;
import java.util.Scanner;
import java.util.UUID;

public class ConsoleView {
    private final Scanner scanner = new Scanner(System.in);

    public String readConsoleCommand(){
        return scanner.hasNextLine() ? scanner.nextLine() : null;
    }

    public void printHelp(){
        System.out.print("""
        Доступные команды:
            help    — список команд
            status  — состояние сервера
            list    — список компьютеров
            stop    — остановка сервера
        """);
    }

    public void printStatus(int total, int online, long uptime) {
        System.out.printf("""
            ===== Состояние сервера =====
            Всего компьютеров: %d
            Онлайн: %d
            Офлайн: %d
            Время работы: %02d:%02d:%02d
            =============================
            """,
            total,
            online,
            total - online,
            uptime / 3600,
            uptime / 60 % 60,
            uptime % 60
        );
    }

    public void printList(Map<UUID, Map<String, Object>> computers) {
        System.out.printf("%-36s | %-20s | %-10s%n",
                "UUID", "Название", "Статус");

        System.out.println("-".repeat(72));

        computers.forEach((uuid, computer) -> {
            System.out.printf("%-36s | %-20s | %-10s%n",
                    uuid,
                    computer.get("display_name"),
                    Boolean.TRUE.equals(computer.get("online"))
                            ? "ONLINE" : "OFFLINE");
        });
    }

    public void printUnknownCommand(String command) {
        System.out.printf("Неизвестная команда: %s%nВведите help для просмотра команд.%n", command);
    }

    public void printStop() {
        System.out.println("""
            =============================
            Завершение работы сервера...
            =============================
            """);
    }
}
