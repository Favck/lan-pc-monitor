package client.system;
import java.util.logging.Logger;



import java.io.IOException;
import java.util.logging.Level;



public class PowerManager {
    private static final Logger LOG = Logger.getLogger(PowerManager.class.getName());

    public static void shutdownPc(){

        String os = System.getProperty("os.name").toLowerCase();
        try{
            if(os.contains("win")){
                new ProcessBuilder("shutdown", "/s", "/t", "0").start();
            }else if(os.contains("mac") || os.contains("linux")){
                new ProcessBuilder("shutdown", "-h", "now").inheritIO().start();
            }else{
                LOG.warning("Невозможно выключить пк. Ну удалось определит OC");
                throw new IOException("Невозможно выключить пк. Ну удалось определит OC");
            }

            LOG.info("Успешный запуск выключения пк");
        }catch(IOException e){
            LOG.log(Level.WARNING,"Ошибка при попытке выключить пк", e);
        }
    }


    public static void rebootPc(){
        String os = System.getProperty("os.name").toLowerCase();
        try{
            if(os.contains("win")){
                new ProcessBuilder("shutdown", "/r", "/t", "0").start();
            }else if(os.contains("mac") || os.contains("linux")){
                new ProcessBuilder("shutdown", "-r", "now").start();
            }else{
                LOG.warning("Невозможно перезагрузить пк. Ну удалось определит OC");
                throw new IOException("Невозможно перезагрузить пк. Ну удалось определит OC");
            }
        
            LOG.info("Успешный запуск перезагрузки пк");
        }catch(IOException e){
            LOG.log(Level.WARNING,"Ошибка при попытке перезагрузить пк", e);
        }
    }


}
