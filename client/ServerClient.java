package client;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.logging.Logger;
import java.util.logging.Level;

public class ServerClient {
    private int port;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final Logger LOG = Logger.getLogger(ServerClient.class.getName());
    private static final UUID id = localOrCreateUUID();
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;


   
    public ServerClient(int port){
        this.port = port;
    }

    public void connect() throws IOException{
        String host = System.getenv().getOrDefault("HOST_IP", "127.0.0.1");
        socket = new Socket(host, port);
        out = new PrintWriter(socket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
    }

    public void send(String json) throws IOException{
        out.println(json);

        if(out.checkError()){
            throw new IOException("Ошибка отправки");
        }
    }
    
    public void disconnect(){
        try{
            if(socket != null){
                socket.close();
            }
        }catch(IOException e){
            LOG.log(Level.SEVERE, "Неудалось закрыть соединение", e);
        }
    }

    public void sendMetrics() throws IOException{

        MetricsCollector metricsCollector = new MetricsCollector();
        Map<String, Object> map = new HashMap<>(metricsCollector.collectAllMetrics());
        map.put("id", id);
        String metrics = mapper.writeValueAsString(map);
        send(metrics);
    }

    public void sendRegister() throws IOException{
        String register = mapper.writeValueAsString(registerPc(socket));
        send(register);
    }

    /**
     * Метод формирующий данные для регистрации пк.
     * {
     * type: "REGISTER",
     * id: UUID,
     * hostname: "mac",
     * display_name: "dis",
     * "mac_address": AA:BB:CC:DD:EE:FF
     * }
    */
    private Map<String, Object> registerPc(Socket socket){
        RegistrationComputer computer = new RegistrationComputer();
        Map<String, Object> data = new HashMap<>();
        data.put("type", "REGISTER");
        data.put("id", id);
        data.put("hostname", computer.getHostname());
        data.put("display_name", computer.getHostname());
        data.put("mac_address", computer.getMacAddress(socket));

        return data;
        }

    public void start(){
        while (true) {
            try{
                connect();
                sendRegister();
                while (true) {
                    sendMetrics();
                    shutdownOrReboot();
                    Thread.sleep(3000);
                }

            }catch(IOException e){
                LOG.warning("Не удалось подключиться " + e.getMessage());
            }catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }finally{
                disconnect();
            }

            try{
                Thread.sleep(3000);
            }catch(InterruptedException e){
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    public void shutdownOrReboot() throws IOException{
        String request = in.readLine();
        switch (request) {
            case "OK":
                break;
            case "REBOOT":
                PowerManager.rebootPc(); 
                break;
            case "SHUTDOWN":
                PowerManager.shutdownPc();
                break;
            default:
                throw new IOException("Ошибка чтения ответа от сервера");
        }
    }

    private static UUID localOrCreateUUID(){
        Properties prop = new Properties();
        Path path = Path.of("agent.properties");

        try{
            if(Files.exists(path)){
                try(InputStream in = Files.newInputStream(path)){
                    prop.load(in);
                }
            }

            if(prop.get("uuid") == null){
                prop.setProperty("uuid", UUID.randomUUID().toString());
                try(OutputStream out = Files.newOutputStream(path)){
                    prop.store(out, null);
                }
            }
            LOG.info("Успешная генерация UUID");
            return UUID.fromString(prop.getProperty("uuid"));
        }catch(IOException e){
            LOG.log(Level.SEVERE, "Ошибка генерации UUID", e);
            throw new IllegalStateException("Ошибка сохранения или загрузки UUID", e);

        }
    }

}
