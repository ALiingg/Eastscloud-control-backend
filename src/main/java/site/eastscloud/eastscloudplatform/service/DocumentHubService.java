package site.eastscloud.eastscloudplatform.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import site.eastscloud.eastscloudplatform.dto.DocumentConnectorDto;
import site.eastscloud.eastscloudplatform.dto.DocumentFileDto;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.util.List;

@Service
public class DocumentHubService {
    private final JdbcTemplate jdbcTemplate;

    public DocumentHubService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void initTables() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS doc_connectors (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "provider VARCHAR(32) NOT NULL," +
                "name VARCHAR(128) NOT NULL," +
                "status VARCHAR(16) NOT NULL DEFAULT 'active'," +
                "config_json TEXT NULL," +
                "last_sync_at DATETIME NULL," +
                "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP" +
                ")");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS doc_files (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "connector_id BIGINT NOT NULL," +
                "provider VARCHAR(32) NOT NULL," +
                "title VARCHAR(255) NOT NULL," +
                "path VARCHAR(512) NULL," +
                "external_url VARCHAR(1024) NULL," +
                "meta_json TEXT NULL," +
                "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "INDEX idx_connector_id(connector_id)," +
                "INDEX idx_title(title)" +
                ")");
    }

    public List<DocumentConnectorDto> listConnectors() {
        String sql = "SELECT id, provider, name, status, config_json, last_sync_at, created_at FROM doc_connectors ORDER BY id DESC";
        return jdbcTemplate.query(sql, (ResultSet rs, int i) -> {
            DocumentConnectorDto dto = new DocumentConnectorDto();
            dto.setId(rs.getLong("id"));
            dto.setProvider(rs.getString("provider"));
            dto.setName(rs.getString("name"));
            dto.setStatus(rs.getString("status"));
            dto.setConfigJson(rs.getString("config_json"));
            dto.setLastSyncAt(rs.getString("last_sync_at"));
            dto.setCreatedAt(rs.getString("created_at"));
            return dto;
        });
    }

    public long createConnector(String provider, String name, String configJson) {
        String sql = "INSERT INTO doc_connectors(provider, name, status, config_json) VALUES (?, ?, 'active', ?)";
        jdbcTemplate.update(sql, provider, name, configJson);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public int markSync(long connectorId) {
        String sql = "UPDATE doc_connectors SET last_sync_at = NOW() WHERE id = ?";
        return jdbcTemplate.update(sql, connectorId);
    }

    public List<DocumentFileDto> listFiles(String query) {
        String base = "SELECT id, connector_id, provider, title, path, external_url, meta_json, updated_at FROM doc_files";
        if (query == null || query.trim().isEmpty()) {
            return jdbcTemplate.query(base + " ORDER BY updated_at DESC LIMIT 200", (rs, i) -> mapFile(rs));
        }
        String sql = base + " WHERE title LIKE ? OR path LIKE ? ORDER BY updated_at DESC LIMIT 200";
        String q = "%" + query.trim() + "%";
        return jdbcTemplate.query(sql, new Object[]{q, q}, (rs, i) -> mapFile(rs));
    }

    public long upsertFile(Long connectorId, String provider, String title, String path, String externalUrl, String metaJson) {
        String sql = "INSERT INTO doc_files(connector_id, provider, title, path, external_url, meta_json, updated_at) VALUES(?,?,?,?,?,?,NOW())";
        jdbcTemplate.update(sql, connectorId, provider, title, path, externalUrl, metaJson);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public int syncConnector(long connectorId) {
        String sql = "SELECT provider, config_json FROM doc_connectors WHERE id = ?";
        List<JSONObject> rows = jdbcTemplate.query(sql, new Object[]{connectorId}, (rs, i) -> {
            JSONObject o = new JSONObject();
            o.put("provider", rs.getString("provider"));
            o.put("config", rs.getString("config_json"));
            return o;
        });
        if (rows.isEmpty()) return 0;

        String provider = rows.get(0).getString("provider");
        String configJson = rows.get(0).getString("config");

        int count = 0;
        if ("synology".equalsIgnoreCase(provider)) {
            count = syncSynologyShares(connectorId, configJson);
        }

        markSync(connectorId);
        return count;
    }

    public long ensureDefaultSynologyConnector() {
        String check = "SELECT id FROM doc_connectors WHERE provider='synology' AND name='Synology NAS' LIMIT 1";
        List<Long> ids = jdbcTemplate.query(check, (rs, i) -> rs.getLong("id"));
        if (!ids.isEmpty()) return ids.get(0);

        JSONObject cfg = new JSONObject();
        cfg.put("baseUrl", "http://192.168.2.2:5000");
        cfg.put("username", "ALing");
        cfg.put("password", "ZLYing529536");

        return createConnector("synology", "Synology NAS", cfg.toJSONString());
    }

    private int syncSynologyShares(long connectorId, String configJson) {
        JSONObject cfg = JSON.parseObject(configJson == null ? "{}" : configJson);
        String baseUrl = cfg.getString("baseUrl");
        String username = cfg.getString("username");
        String password = cfg.getString("password");

        if (baseUrl == null || username == null || password == null) {
            return 0;
        }

        try {
            String sid = synologyLogin(baseUrl, username, password);
            if (sid == null) return 0;

            String url = baseUrl + "/webapi/entry.cgi?api=SYNO.FileStation.List&version=2&method=list_share&_sid=" +
                    URLEncoder.encode(sid, "UTF-8");
            JSONObject resp = JSON.parseObject(httpGet(url));
            if (!resp.getBooleanValue("success")) return 0;

            JSONArray shares = resp.getJSONObject("data").getJSONArray("shares");
            int inserted = 0;
            for (int i = 0; i < shares.size(); i++) {
                JSONObject s = shares.getJSONObject(i);
                String name = s.getString("name");
                String path = s.getString("path");
                String externalUrl = baseUrl + "/";
                upsertFile(connectorId, "synology", name, path, externalUrl, s.toJSONString());
                inserted++;
            }
            return inserted;
        } catch (Exception e) {
            return 0;
        }
    }

    private String synologyLogin(String baseUrl, String username, String password) throws Exception {
        String url = baseUrl + "/webapi/entry.cgi?api=SYNO.API.Auth&version=7&method=login&session=FileStation&format=sid"
                + "&account=" + URLEncoder.encode(username, "UTF-8")
                + "&passwd=" + URLEncoder.encode(password, "UTF-8");

        JSONObject obj = JSON.parseObject(httpGet(url));
        if (!obj.getBooleanValue("success")) return null;
        return obj.getJSONObject("data").getString("sid");
    }

    private String httpGet(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(20000);

        BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder response = new StringBuilder();
        String inputLine;
        while ((inputLine = in.readLine()) != null) {
            response.append(inputLine);
        }
        in.close();
        return response.toString();
    }

    private DocumentFileDto mapFile(ResultSet rs) throws java.sql.SQLException {
        DocumentFileDto dto = new DocumentFileDto();
        dto.setId(rs.getLong("id"));
        dto.setConnectorId(rs.getLong("connector_id"));
        dto.setProvider(rs.getString("provider"));
        dto.setTitle(rs.getString("title"));
        dto.setPath(rs.getString("path"));
        dto.setExternalUrl(rs.getString("external_url"));
        dto.setMetaJson(rs.getString("meta_json"));
        dto.setUpdatedAt(rs.getString("updated_at"));
        return dto;
    }
}
