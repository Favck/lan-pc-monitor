package client;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.net.InetAddress;
import com.sun.management.OperatingSystemMXBean;
/**
 * 
 * MetricsCollector
 * Возвращает json с собранными метриками 
 * Сколько занято RAM, сколько занято памяти и загрузка процессора.
 * {
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "hostname": "Nikita-MacBook",
  "cpuPercent": 23.4,
  "ramUsedMB": 8000,
  "ramTotalMB": 16000,
  "ramLoadPercent": 50,
  "diskUsedMB": 200000,
  "diskTotalMB": 500000,
  "diskPercent": 50.
    }
 */

public class MetricsCollector {
    private OperatingSystemMXBean osParam;

    public MetricsCollector(){
        osParam = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
    }


    public Map<String, Object> collectAllMetrics(){

        Map<String, Object> ram = collectRAM();
        Map<String, Object> disk = collectDiskMemory();

        return  Map.of("id", UUID.randomUUID().toString(), 
        "hostname", getHostname(), 
        "cpuPercent", collectСpu(),
        "ramUsedMB", ram.get("ramUsedMb"), 
        "ramTotalMB", ram.get("ramTotalMb"),
        "ramLoadMB", ram.get("ramLoadPercent"),
        "diskUsedMB",disk.get("diskUsedMB"),
        "diskTotalMB", disk.get("diskTotalMB"), 
        "diskPercent", disk.get("diskPercent"));
    }

    public double collectСpu(){
         
        osParam.getCpuLoad();

        double cpuLoadPercentage = osParam.getCpuLoad() * 100;
        return cpuLoadPercentage;
    }

    public Map<String, Object> collectRAM(){

        long totalRamBytes = osParam.getTotalMemorySize(); //Максимум RAM
        long freeRamBytes = osParam.getFreeMemorySize(); // Свободный RAM
        long usedRamBytes = totalRamBytes - freeRamBytes;
        
        long totalRamMb = totalRamBytes/(1024 * 1024);
        long usedRamMb = usedRamBytes/(1024*1024);
        
        double ramLoadPercent = totalRamMb > 0 ? (double) (usedRamMb * 100)/totalRamMb : 0;

        return Map.of("ramTotalMb", totalRamMb, "ramUsedMb", usedRamMb, "ramLoadPercent", ramLoadPercent);
    }

    public Map<String, Object> collectDiskMemory(){
        long totalBytes = 0;
        long usedBytes = 0;

        //Пробегаемся по всем корневым каталогам
        for(File root : File.listRoots()){
            long total = root.getTotalSpace();

            if(total == 0) continue;

            totalBytes += total;
            usedBytes += (total- root.getUsableSpace());
        }

        double totalMb = totalBytes/(1024 * 1024);
        double usedMb = usedBytes/(1024 * 1024);
        double usedPercentage = totalMb > 0 ? (double)(usedMb * 100)/totalMb : 0;

        return Map.of("diskTotalMB",totalMb, "diskUsedMB", usedMb, "diskPercent", usedPercentage);
    }

    public String getHostname(){
        try{
            return  InetAddress.getLocalHost().getHostName();
        }catch(UnknownHostException e){
            return  "uncknown-host";
        }
    }
}
