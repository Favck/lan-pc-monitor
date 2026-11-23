package client;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.logging.Logger;
import java.util.logging.Level;

public class ServerClient {
    private int port;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final Logger LOG = Logger.getLogger(ServerClient.class.getName());

    public ServerClient(int port){
        this.port = port;
    }

    public void send() throws IOException{

        MetricsCollector metricsCollector = new MetricsCollector();
        String metrics = mapper.writeValueAsString(metricsCollector.collectAllMetrics());

        try (Socket socket = new Socket("127.0.0.1", port)) {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));

            out.write(metrics);
            out.newLine();
            out.flush();

            String response = in.readLine();
            LOG.info("Успешная отправка данных");
            System.out.println("Сервер клиенту: " + response);
        }catch(Exception e){
            LOG.log(Level.SEVERE, "Ошибка подключения к серверу", e);
        }
    }
}
