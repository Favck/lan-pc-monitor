package client.system;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.HexFormat;
import java.util.logging.Logger;

import client.net.ServerClient;

import java.util.logging.Level;




public class RegistrationComputer {
    private static final Logger LOG = Logger.getLogger(ServerClient.class.getName());

    public String getMacAddress(Socket socket){
        try{
            NetworkInterface net = NetworkInterface.getByInetAddress(socket.getLocalAddress());
            if(net == null) return null;

            byte[] mac = net.getHardwareAddress();
            if(mac == null) return null;
            LOG.info("Успешное определение мак адреса");
            return HexFormat.ofDelimiter(":").formatHex(mac);
        }catch(SocketException e){
            LOG.log(Level.WARNING,"Ошибка при определении MAC-адреса", e);
            return null;
        }
    }


    public String getHostname(){
        try{
            return  InetAddress.getLocalHost().getHostName();
        }catch(UnknownHostException e){
            LOG.log(Level.WARNING, "Не смогли определить хост", e);
            return  "uncknown-host";
        }
    }
}
