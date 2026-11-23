package client;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.net.UnknownHostException;
import oshi.SystemInfo;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;
import java.util.Map;
import java.util.UUID;
import java.net.InetAddress;
import com.sun.management.OperatingSystemMXBean;
import java.util.logging.Logger;
import java.util.logging.Level;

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
    private static final Logger LOG = Logger.getLogger(MetricsCollector.class.getName());

    public MetricsCollector(){
        osParam = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
    }


    public Map<String, Object> collectAllMetrics(){

        Map<String, Object> ram = collectRAM();
        Map<String, Object> disk = collectDiskMemory();
        LOG.fine("Успешный сбор метрик");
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
        double cpuLoadPercentage = osParam.getCpuLoad() * 100;
        return cpuLoadPercentage;
    }

    public Map<String, Object> collectRAM(){

        SystemInfo si = new SystemInfo();
        HardwareAbstractionLayer hal = si.getHardware();
        GlobalMemory memory = hal.getMemory();
        double totalRamMB = memory.getTotal() / 1024 / 1024; 
        double availableRamMB = memory.getAvailable()/ 1024 / 1024; 

        double ramLoadPercent = totalRamMB > 0 ? (double) (availableRamMB * 100)/totalRamMB : 0;

        LOG.fine("Успешный сбор метрик RAM");

        return Map.of("ramTotalMb", totalRamMB, "ramUsedMb", availableRamMB, "ramLoadPercent", ramLoadPercent);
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
        LOG.fine("Успешный сбор метрик для памяти жёсткого диска");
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
