package client;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.logging.Level;



public class AgentApp {

    private static final Logger AGENT_LOG = Logger.getLogger("client");
    public static void main(String[] args) {
        ServerClient client = new ServerClient(8000);
        try{
            configureLogging();
            client.send();
        }catch(Exception e){
            e.printStackTrace();
            
        }
    }
    
    private static void configureLogging() throws IOException{
        Files.createDirectories(Path.of("logs"));
        FileHandler file = new FileHandler("logs/agent-%g.log", 1_000_000, 3, true);
        file.setEncoding("UTF-8");
        file.setFormatter(new SimpleFormatter());
        file.setLevel(Level.INFO);

        AGENT_LOG.addHandler(file);
    }
}
