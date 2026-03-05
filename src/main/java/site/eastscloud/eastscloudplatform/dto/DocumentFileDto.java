package site.eastscloud.eastscloudplatform.dto;

import lombok.Data;

@Data
public class DocumentFileDto {
    private Long id;
    private Long connectorId;
    private String provider;
    private String title;
    private String path;
    private String externalUrl;
    private String updatedAt;
    private String metaJson;
}
