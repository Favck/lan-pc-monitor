package server;

import java.util.Map;
import java.util.UUID;
import java.util.jar.Manifest;

import io.github.cdimascio.dotenv.Dotenv;

public class ConsoleController {
    TcpServer tcp;
    ConsoleView view;
    private final long offlineTimeoutMs =
        Long.parseLong(Dotenv.load().get("OFFLINE_TIMEOUT"));

    public ConsoleController(TcpServer server, ConsoleView view){
        this.tcp = server;
        this.view = view;
    }

    public void start(){
        String command;
        while ((command = view.readConsoleCommand()) != null) {
            command = command.strip();
            switch (command.toLowerCase()) {
                case "" -> { continue; }
                case "help" -> view.printHelp();
                case "status" -> {

                    Map<UUID, Map<String, Object>> computers = tcp.getComputers();
                    long now = System.currentTimeMillis();
                    int online = 0;

                    for (UUID uuid : computers.keySet()) {
                        Long lastSeen = tcp.getLastSeen().get(uuid);
                        if (lastSeen != null && now - lastSeen < offlineTimeoutMs) {
                            online++;
                        }
                    }

                    long uptime = java.lang.management.ManagementFactory
                            .getRuntimeMXBean().getUptime() / 1000;

                    view.printStatus(computers.size(), online, uptime);
                }
                case "list" -> view.printList(tcp.getComputers());
                case "stop" -> {
                    view.printStop();
                    tcp.stop();
                    return;
                }
                default -> view.printUnknownCommand(command);
            }
        }
    }
}
