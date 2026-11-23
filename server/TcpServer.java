package server;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

public class TcpServer {
    private int port;
    private static final Logger LOG = Logger.getLogger(TcpServer.class.getName());
    private final ObjectMapper mapper = new ObjectMapper();

    public TcpServer(int port){
        this.port = port;
    }

    public void start() throws IOException{
        ExecutorService workers = Executors.newFixedThreadPool(3);
        try (ServerSocket listener = new ServerSocket(port)) {
            LOG.info("Сервер ожидает на порту " + port);
            while (true) {
                Socket socket = listener.accept();
                LOG.fine("Агент подключился: " + socket.getRemoteSocketAddress());
                Runnable task = () -> handleClient(socket);
                workers.execute(task);
            
            }

        }catch(IOException e){
            LOG.log(Level.SEVERE, "Сбой TCP-сервера", e);
        }finally{
            workers.shutdown();
            LOG.info("Успешное закрытие потоков");
        }
    }


    private void handleClient(Socket socket){
        try(socket){
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));

            String request = in.readLine();
            try{
                Map<String, Object> metrics = mapper.readValue(request, new TypeReference<Map<String, Object>>() {});
                LOG.fine("Успешное преобразование данных от клиента");
                out.write("OK");
                LOG.info("Сервер успешно обработал клиента");
            }catch(Exception e){
                out.write("ERROR");
                LOG.log(Level.SEVERE, "Ошибка при чтении метрик.", e);
            }
            out.newLine();
            out.flush();

        }catch(IOException e){
            LOG.log(Level.SEVERE, "Ошибка сервера при работае с клиентом", e);
        }
    }
}