package server;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.logging.Level;
import io.github.cdimascio.dotenv.Dotenv;
import server.controller.ConsoleController;
import server.controller.MonitorController;
import server.controller.TcpServer;
import server.controller.WebServer;
import server.model.DataBaseManager;
import server.view.ConsoleView;



public class ServerApp {

    private static final Logger SERVER_LOG = Logger.getLogger("server");
    public static void main(String[] args) {
        try{
            configureLogging();
        }catch(IOException e){
            SERVER_LOG.log(Level.SEVERE, "Ошибка при создании логгера", e);
        }
        
        Dotenv dotenv = Dotenv.load();
        DataBaseManager bd = new DataBaseManager(dotenv.get("url"), dotenv.get("user"), dotenv.get("password"));
        bd.initTable();
        MonitorController monitor = new MonitorController(bd, Long.parseLong(dotenv.get("OFFLINE_TIMEOUT")));
        TcpServer server = new TcpServer(Integer.parseInt(dotenv.get("TCP_PORT")), monitor);
        WebServer web = new WebServer(monitor);
        web.start();
        try{
            
            getInfoIp();
            ConsoleController console = new ConsoleController(monitor, new ConsoleView(), server::stop);
            Thread consoleThread = new Thread(console::start);
            consoleThread.setDaemon(true);
            consoleThread.start();
            server.start();
        }catch(Exception e){
            SERVER_LOG.log(Level.SEVERE, "Ошибка запуска сервера", e);
        }
    }

    private static void getInfoIp() throws Exception{
        for(NetworkInterface net : Collections.list(NetworkInterface.getNetworkInterfaces())){
            if(!net.isUp() || net.isLoopback()){
                continue;
            }

                for(var address : Collections.list(net.getInetAddresses())){
                    if(address instanceof Inet4Address && !address.isLinkLocalAddress()){
                        SERVER_LOG.info(net.getName() + " HOST_IP=" + address.getHostAddress());
                    }
                }
            }
    }

    private static void configureLogging() throws IOException{
        System.setProperty(
            "java.util.logging.SimpleFormatter.format",
            "[%1$tT] [%4$s] %5$s%6$s%n"
        );
        //Логи для сервера
        Files.createDirectories(Path.of("logs"));
        FileHandler file = new FileHandler("logs/server-%g.log", 1_000_000, 3, true);
        file.setEncoding("UTF-8");
        file.setFormatter(new SimpleFormatter());
        file.setLevel(Level.FINE);
        SERVER_LOG.addHandler(file);
        SERVER_LOG.setLevel(Level.FINE);
        //Логгер для бд
        Logger dbLogger = Logger.getLogger(DataBaseManager.class.getName());
        FileHandler dbFile = new FileHandler(
            "logs/database-%g.log", 1_000_000, 3, true
        );
        dbFile.setEncoding("UTF-8");
        dbFile.setFormatter(new SimpleFormatter());
        dbFile.setLevel(Level.INFO);
        dbLogger.addHandler(dbFile);


        //Логи для ошибок
        FileHandler errorFile = new FileHandler(
            "logs/errors-%g.log", 1_000_000, 3, true
        );

        errorFile.setEncoding("UTF-8");
        errorFile.setFormatter(new SimpleFormatter());
        errorFile.setLevel(Level.SEVERE);

        SERVER_LOG.addHandler(errorFile);
    }
}
