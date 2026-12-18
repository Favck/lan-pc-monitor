package server.controller;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import server.model.DataBaseManager;

public class MonitorController {
    private final DataBaseManager managerBd;
    private final long offlineTimeoutMs;
    private final Map<UUID, Map<String, Object>> computers = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Object>> latestMetrics = new ConcurrentHashMap<>();
    private final Map<UUID, String> pendingCommands = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSeen = new ConcurrentHashMap<>();

    public MonitorController(DataBaseManager bd, long offlineTimeoutMs) {
        this.managerBd = bd;
        this.offlineTimeoutMs = offlineTimeoutMs;
        computers.putAll(bd.getAllComputers());
    }

    public void handleMetric(Map<String, Object> data) {
        UUID id = UUID.fromString((String) data.get("id"));
        managerBd.addMetrics(data);
        latestMetrics.put(id, data);
        lastSeen.put(id, System.currentTimeMillis());
    }

    public void handleRegister(Map<String, Object> data) throws SQLException {
        UUID id = UUID.fromString((String) data.get("id"));
        data.put("display_name", managerBd.addComputer(data));
        computers.put(id, data);
    }

    public boolean deleteComputer(UUID id) {
        if (!managerBd.deleteComputer(id)) {
            return false;
        }
        computers.remove(id);
        latestMetrics.remove(id);
        pendingCommands.remove(id);
        lastSeen.remove(id);
        return true;
    }

    public boolean hasComputer(UUID id) {
        return computers.containsKey(id);
    }

    public void renameComputer(UUID id, String name) {
        if (!hasComputer(id)) {
            return;
        }

        managerBd.renameComputer(id, name);
        computers.computeIfPresent(id, (key, computer) -> {
            var copy = new HashMap<>(computer);
            copy.put("display_name", name);
            return copy;
        });
    }

    public boolean isOnline(UUID id) {
        Long seen = lastSeen.get(id);
        return seen != null && System.currentTimeMillis() - seen < offlineTimeoutMs;
    }

    public Map<UUID, Map<String, Object>> getComputers() {
        Map<UUID, Map<String, Object>> result = new HashMap<>();
        computers.forEach((id, computer) -> {
            var copy = new HashMap<>(computer);
            copy.put("online", isOnline(id));
            result.put(id, copy);
        });
        return result;
    }

    public Map<UUID, Map<String, Object>> getLatestMetrics() {
        return new HashMap<>(latestMetrics);
    }

    public List<Object[]> getMetricHistory(UUID id) throws SQLException {
        return managerBd.getMetricHistory(id);
    }

    public void queueCommand(UUID id, String command) {
        pendingCommands.put(id, command);
    }

    public String takeCommand(UUID id) {
        return pendingCommands.remove(id);
    }
}
