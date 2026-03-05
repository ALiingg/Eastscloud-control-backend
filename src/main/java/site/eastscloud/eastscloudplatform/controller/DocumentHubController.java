package site.eastscloud.eastscloudplatform.controller;

import com.baison.e3plus.common.message.Result;
import org.springframework.web.bind.annotation.*;
import site.eastscloud.eastscloudplatform.dto.DocumentConnectorDto;
import site.eastscloud.eastscloudplatform.dto.DocumentFileDto;
import site.eastscloud.eastscloudplatform.service.DocumentHubService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/eastscloud-control/docs")
public class DocumentHubController {

    private final DocumentHubService documentHubService;

    public DocumentHubController(DocumentHubService documentHubService) {
        this.documentHubService = documentHubService;
    }

    @PostMapping("/bootstrap/synology")
    public Result<Map<String, Object>> bootstrapSynology() {
        long id = documentHubService.ensureDefaultSynologyConnector();
        int synced = documentHubService.syncConnector(id);
        Map<String, Object> data = new HashMap<>();
        data.put("connectorId", id);
        data.put("synced", synced);
        return Result.success(data);
    }

    @GetMapping("/connectors")
    public Result<List<DocumentConnectorDto>> listConnectors() {
        return Result.success(documentHubService.listConnectors());
    }

    @PostMapping("/connectors")
    public Result<Map<String, Object>> createConnector(@RequestBody Map<String, Object> body) {
        String provider = String.valueOf(body.getOrDefault("provider", ""));
        String name = String.valueOf(body.getOrDefault("name", ""));
        String configJson = String.valueOf(body.getOrDefault("configJson", "{}"));

        long id = documentHubService.createConnector(provider, name, configJson);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("message", "created");
        return Result.success(data);
    }

    @PostMapping("/connectors/{id}/sync")
    public Result<Map<String, Object>> syncConnector(@PathVariable("id") Long id) {
        int synced = documentHubService.syncConnector(id);
        Map<String, Object> data = new HashMap<>();
        data.put("synced", synced);
        data.put("message", "synced");
        return Result.success(data);
    }

    @GetMapping("/files")
    public Result<List<DocumentFileDto>> listFiles(@RequestParam(value = "q", required = false) String q) {
        return Result.success(documentHubService.listFiles(q));
    }

    @PostMapping("/files")
    public Result<Map<String, Object>> addFile(@RequestBody Map<String, Object> body) {
        Long connectorId = Long.valueOf(String.valueOf(body.getOrDefault("connectorId", "0")));
        String provider = String.valueOf(body.getOrDefault("provider", ""));
        String title = String.valueOf(body.getOrDefault("title", ""));
        String path = String.valueOf(body.getOrDefault("path", ""));
        String externalUrl = String.valueOf(body.getOrDefault("externalUrl", ""));
        String metaJson = String.valueOf(body.getOrDefault("metaJson", "{}"));

        long id = documentHubService.upsertFile(connectorId, provider, title, path, externalUrl, metaJson);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("message", "created");
        return Result.success(data);
    }
}
