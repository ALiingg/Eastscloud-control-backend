package site.eastscloud.eastscloudplatform.dto;

import lombok.Data;

@Data
public class DocumentConnectorDto {
    private Long id;
    private String provider; // dingtalk | synology | google
    private String name;
    private String status;   // active | disabled
    private String configJson;
    private String lastSyncAt;
    private String createdAt;
}
