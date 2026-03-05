package site.eastscloud.eastscloudplatform.dto;

import lombok.Data;

@Data
public class EastsCloudControlPasswordDto {
    private String username;
    private String oldPassword;
    private String newPassword;
}
