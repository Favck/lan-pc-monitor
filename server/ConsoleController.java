package server;

public class ConsoleController {
    TcpServer tcp;
    ConsoleView view;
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
                    var computers = tcp.getComputers();
                    int online = 0;
                    for (var computer : computers.values()) {
                        if (Boolean.TRUE.equals(computer.get("online"))) online++;
                    }
                    long uptime = java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime() / 1000;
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
