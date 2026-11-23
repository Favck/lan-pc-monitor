package server;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;


public class TcpServer {
    private int port;
    private static final Logger LOG = Logger.getLogger(TcpServer.class.getName());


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
            System.out.println(request);

            out.write("PONG");
            out.newLine();
            out.flush();
            LOG.info("Сервер успешно обработал клиента");

        }catch(IOException e){
            LOG.log(Level.SEVERE, "Ошибка сервера при работае с клиентом", e);
        }
    }
}