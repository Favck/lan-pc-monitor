package client.net;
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
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;

import client.system.MetricsCollector;
import client.system.PowerManager;
import client.system.RegistrationComputer;

import java.util.logging.Logger;
import java.util.logging.Level;

public class ServerClient {
    private int port;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final Logger LOG = Logger.getLogger(ServerClient.class.getName());
    private static final Properties SETTINGS = loadOrCreateSettings();
    private static final UUID id = UUID.fromString(SETTINGS.getProperty("uuid"));
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;


   
    public ServerClient(int port){
        this.port = port;
    }

    public void connect() throws IOException{
        socket = new Socket(SETTINGS.getProperty("HOST_IP"), port);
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
                LOG.info("Подключение установлено!");
                sendRegister();
                while (true) {
                    sendMetrics();
                    shutdownOrReboot();
                    Thread.sleep(3000);
                    LOG.info("Данные отправлены");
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
        if(request == null){
            throw new IOException("Сервер закрыл соединение");
        }
        switch (request) {
            case "OK":
                break;
            case "REBOOT":
                PowerManager.rebootPc(); 
                break;
            case "SHUTDOWN":
                PowerManager.shutdownPc();
                break;
            case "STOP_AGENT":
                LOG.info("Завершение работы агента по команде сервера");
                send("{\"type\":\"AGENT_STOPPED\"}");
                disconnect();
                System.exit(0);
                break;
            default:
                throw new IOException("Ошибка чтения ответа от сервера");
        }
    }

    private static Properties loadOrCreateSettings(){
        Properties prop = new Properties();
        Path path = Path.of("agent.properties").toAbsolutePath();

        try{
            boolean settingsExist = Files.exists(path);
            if(settingsExist){
                try(InputStream in = Files.newInputStream(path)){
                    prop.load(in);
                }
            }

            boolean needsUuid = prop.getProperty("uuid") == null;
            if(needsUuid){
                prop.setProperty("uuid", UUID.randomUUID().toString());
            }

            String savedHost = prop.getProperty("HOST_IP", "");
            String environmentHost = System.getenv("HOST_IP");
            String host = environmentHost == null || environmentHost.isBlank()
                    ? savedHost.strip()
                    : environmentHost.strip();
            if(host.isEmpty()){
                host = "127.0.0.1";
            }

            if(needsUuid || !host.equals(savedHost)){
                prop.setProperty("HOST_IP", host);
                Path temp = Files.createTempFile(path.getParent(), "agent-", ".tmp");
                try{
                    if(settingsExist){
                        Files.copy(path, temp, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                    }
                    try(OutputStream out = Files.newOutputStream(temp)){
                        prop.store(out, null);
                    }
                    Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                }finally{
                    Files.deleteIfExists(temp);
                }
            }
            return prop;
        }catch(IOException e){
            LOG.log(Level.SEVERE, "Ошибка загрузки или сохранения настроек агента", e);
            throw new IllegalStateException("Ошибка загрузки или сохранения настроек агента", e);

        }
    }

}
