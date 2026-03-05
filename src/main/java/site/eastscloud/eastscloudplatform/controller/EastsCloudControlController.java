package site.eastscloud.eastscloudplatform.controller;

import com.baison.e3plus.common.message.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import site.eastscloud.eastscloudplatform.dto.EastsCloudControlCodeGetDto;
import site.eastscloud.eastscloudplatform.dto.EastsCloudControlPasswordDto;
import site.eastscloud.eastscloudplatform.dto.UserLoginDto;
import site.eastscloud.eastscloudplatform.dto.UserRegisterDto;
import site.eastscloud.eastscloudplatform.service.EastsCloudControlService;
import site.eastscloud.eastscloudplatform.util.AuthUtil;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/eastscloud-control")
public class EastsCloudControlController {
    @Autowired
    private final EastsCloudControlService EastsCloudControlService;
    @Autowired
    private AuthUtil authUtil;

    public EastsCloudControlController(EastsCloudControlService EastsCloudControlService) {
        this.EastsCloudControlService = EastsCloudControlService;
    }

    @GetMapping("/health")
    public Result<String> health() {
        return Result.success("ok");
    }

    @GetMapping("/version")
    public Result<String> version() {
        return Result.success("eastscloud-control-backend/1.0.0");
    }

    @PostMapping("/login")
    public ResponseEntity<Result<String>> login(@RequestBody UserLoginDto dto) throws Exception {
        String token = EastsCloudControlService.login(dto.getUsername(), dto.getPassword());
        String level = EastsCloudControlService.getLevelByUserName(dto.getUsername());
        if (token == null) {
            return ResponseEntity.badRequest().body(Result.error("登录失败"));
        }

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + token);
        return ResponseEntity.ok().headers(headers).body(Result.success(level));
    }

    @PostMapping("/refresh")
    public Result<String> refresh(HttpServletRequest request) {
        String username = authUtil.getUsernameFromRequest(request);
        if (username == null) {
            return Result.error("无效的 token");
        }
        String token = EastsCloudControlService.refreshToken(username);
        return Result.success(token);
    }

    @GetMapping("/me")
    public Result<Map<String, String>> me(HttpServletRequest request) {
        String username = authUtil.getUsernameFromRequest(request);
        if (username == null) {
            return Result.error("无效的 token");
        }
        Map<String, String> data = new HashMap<>();
        data.put("username", username);
        data.put("level", EastsCloudControlService.getLevelByUserName(username));
        return Result.success(data);
    }

    @PostMapping("/import")
    public Result<Boolean> importCodes(@RequestBody String jsonArray) {
        return Result.success(EastsCloudControlService.parseAndSave(jsonArray));
    }

    @GetMapping("/chatgpt")
    public Result<String> chatgpt() {
        return Result.success(EastsCloudControlService.getChatGptCode());
    }

    @GetMapping("/allControlCodes")
    public Result<Map<String, EastsCloudControlCodeGetDto>> getAllControlCodes() {
        return Result.success(EastsCloudControlService.getAllControlCodes());
    }

    @PostMapping("/changePassword")
    public Result<String> changePassword(@RequestBody EastsCloudControlPasswordDto dto) {
        try {
            EastsCloudControlService.changePassword(dto.getUsername(), dto.getOldPassword(), dto.getNewPassword());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.toString());
        }
    }

    @PostMapping("/register")
    public Result<String> register(@RequestBody UserRegisterDto dto) {
        try {
            EastsCloudControlService.register(dto.getUsername(), dto.getPassword());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.toString());
        }
    }

    @PostMapping("/check")
    public Result<String> check(HttpServletRequest request) {
        String username = authUtil.getUsernameFromRequest(request);
        if (username == null) {
            return Result.error("无效的 token");
        }
        return Result.success(EastsCloudControlService.getLevelByUserName(username));
    }
}
