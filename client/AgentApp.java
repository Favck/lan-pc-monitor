package client;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import client.net.ServerClient;

import java.util.logging.Level;



public class AgentApp {

    private static final Logger AGENT_LOG = Logger.getLogger("client");
    public static void main(String[] args) {
        ServerClient client = new ServerClient(8000);
        configureLogging();
        client.start();
    }
    
    private static void configureLogging(){
        try{
            System.setProperty(
            "java.util.logging.SimpleFormatter.format",
            "[%1$tT] [%4$s] %5$s%6$s%n");


            for (Handler handler : Logger.getLogger("").getHandlers()) {
                if (handler instanceof ConsoleHandler) {
                    handler.setEncoding("UTF-8");
                    handler.setFormatter(new SimpleFormatter());
                }
            }


            Files.createDirectories(Path.of("logs"));
            FileHandler file = new FileHandler("logs/agent-%g.log", 1_000_000, 3, true);
            file.setEncoding("UTF-8");
            file.setFormatter(new SimpleFormatter());
            file.setLevel(Level.INFO);

            AGENT_LOG.addHandler(file);
        }catch(IOException | SecurityException e){
            AGENT_LOG.warning("Ошибка конфигурации логгера " + e.getMessage());
        }

        
    }
}
