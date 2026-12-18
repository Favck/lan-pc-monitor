package server.controller;

import server.view.ConsoleView;

public class ConsoleController {
    private final MonitorController monitor;
    private final ConsoleView view;
    private final Runnable stopServer;

    public ConsoleController(MonitorController monitor, ConsoleView view, Runnable stopServer){
        this.monitor = monitor;
        this.view = view;
        this.stopServer = stopServer;
    }

    public void start(){
        String command;
        while ((command = view.readConsoleCommand()) != null) {
            command = command.strip();
            switch (command.toLowerCase()) {
                case "" -> { continue; }
                case "help" -> view.printHelp();
                case "status" -> {

                    var computers = monitor.getComputers();
                    int online = 0;

                    for (var computer : computers.values()) {
                        if (Boolean.TRUE.equals(computer.get("online"))) {
                            online++;
                        }
                    }

                    long uptime = java.lang.management.ManagementFactory
                            .getRuntimeMXBean().getUptime() / 1000;

                    view.printStatus(computers.size(), online, uptime);
                }
                case "list" -> view.printList(monitor.getComputers());
                case "stop" -> {
                    view.printStop();
                    stopServer.run();
                    return;
                }
                default -> view.printUnknownCommand(command);
            }
        }
    }
}
