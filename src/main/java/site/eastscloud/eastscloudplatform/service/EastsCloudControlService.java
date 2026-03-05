package site.eastscloud.eastscloudplatform.service;

import cn.hutool.core.date.DateTime;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import site.eastscloud.eastscloudplatform.dto.EastsCloudControlCodeDto;
import site.eastscloud.eastscloudplatform.dto.EastsCloudControlCodeGetDto;
import site.eastscloud.eastscloudplatform.entity.EastsCloudControlCode;
import site.eastscloud.eastscloudplatform.mapper.EastsCloudControlMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorConfig;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class EastsCloudControlService {

    private final EastsCloudControlMapper EastsCloudControlMapper;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    public EastsCloudControlService(EastsCloudControlMapper EastsCloudControlMapper,
                          ObjectMapper objectMapper, JdbcTemplate jdbcTemplate) {
        this.EastsCloudControlMapper = EastsCloudControlMapper;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 将前端传过来的 JSON 数组解析成 List<controlCode>，批量插入数据库，
     * 最后转换成 List<otpCodeDto> 返回给调用方。
     *
     * @param jsonArray 前端传过来的 JSON 数组字符串
     * @return 解析并插入后的 DTO 列表
     */
    public boolean parseAndSave(String jsonArray) {
        try {
            List<EastsCloudControlCode> list = JSONArray.parseArray(jsonArray, EastsCloudControlCode.class);

            for (EastsCloudControlCode entity : list) {
                String sql = "INSERT INTO control_code_info " +
                        "(account, accountId, algorithm, appname, digits, code_interval, issuer, secret) " +
                        "VALUES (?,      ?,         ?,         ?,       ?,      ?,        ?,      ?)";
                jdbcTemplate.update(
                        sql,
                        entity.getAccount(),
                        entity.getAccountId(),
                        entity.getAlgorithm(),
                        entity.getAppname(),
                        entity.getDigits(),
                        entity.getInterval(),
                        entity.getIssuer(),
                        entity.getSecret()
                );
            }

            return true;

        } catch (Exception e) {
            throw new RuntimeException("解析或保存 Control Code JSON 失败", e);
        }
    }
    // 1. 构造一个仅包含 ChatGPT 项目的 JSON 数组
    String chatGptJson =
            "{" +
            "\"account\":\"chatgpt@test.com\"," +
            "\"accountId\":\"OpenAI:chatgpt@test.com\"," +
            "\"algorithm\":\"SHA1\"," +
            "\"appname\":\"ChatGPT\"," +
            "\"digits\":6," +
            "\"interval\":30," +
            "\"issuer\":\"OpenAI\"," +
            "\"platform\":\"Android\"," +
            "\"secret\":\"I5RCSMKNKREWK32FH5WUOZZKKRQS6XTV\"," +
            "\"uuid\":\"test-chatgpt\"" +
            "}";


    public Map<String, EastsCloudControlCodeGetDto> getAllControlCodes() {
        String sql = "SELECT * FROM control_code_info";
        // 假设 control_code_info 表里包含：appname、secret、digits、code_interval（单位：秒）
        List<Map<String, Object>> result = jdbcTemplate.queryForList(sql);

        Map<String, EastsCloudControlCodeGetDto> resp = new HashMap<>();

        long nowMillis = System.currentTimeMillis();
        long nowSec = nowMillis / 1000L;

        for (Map<String, Object> row : result) {
            String appname = row.get("appname").toString();
            String secret = row.get("secret").toString();
            int digits = Integer.parseInt(row.get("digits").toString());
            long codeIntervalSeconds = Long.parseLong(row.get("code_interval").toString());

            // 1) 构造 GoogleAuthenticatorConfig
            GoogleAuthenticatorConfig config = new GoogleAuthenticatorConfig.GoogleAuthenticatorConfigBuilder()
                    .setCodeDigits(digits)
                    // 将 code_interval（单位：秒）转换为 毫秒
                    .setTimeStepSizeInMillis(codeIntervalSeconds * 1000L)
                    .build();

            GoogleAuthenticator gAuth = new GoogleAuthenticator(config);

            // 2) 生成当前这一时刻的 TOTP
            int currentCode = gAuth.getTotpPassword(secret);
            String codeStr = String.format("%0" + digits + "d", currentCode);

            // 3) 计算剩余秒数：ttlSec
            //    当前完整步数 index = floor(nowSec / codeIntervalSeconds)
            long currentStepIndex = nowSec / codeIntervalSeconds;
            //    下一个窗口起始时间戳（秒）：
            long nextStepStartSec = (currentStepIndex + 1) * codeIntervalSeconds;
            //    剩余秒数
            long ttlSec = nextStepStartSec - nowSec;
            if (ttlSec < 0) {
                ttlSec = 0;
            }

            // 4) 把 code 与 ttl 放到 DTO 里
            EastsCloudControlCodeGetDto dto = new EastsCloudControlCodeGetDto();
            dto.setCode(codeStr);
            dto.setTtl(ttlSec);
            resp.put(appname, dto);
        }

        return resp;
    }
    public String getChatGptCode() {

        Map<String, EastsCloudControlCodeGetDto> resp = new HashMap<>();

        long nowMillis = System.currentTimeMillis();
        long nowSec = nowMillis / 1000L;
        JSONObject chatgpt = JSONObject.parseObject(chatGptJson);
        String appname = chatgpt.get("appname").toString();
        String secret = chatgpt.get("secret").toString();
        int digits = Integer.parseInt(chatgpt.get("digits").toString());
        long codeIntervalSeconds = Long.parseLong(chatgpt.get("interval").toString());

        // 1) 构造 GoogleAuthenticatorConfig
        GoogleAuthenticatorConfig config = new GoogleAuthenticatorConfig.GoogleAuthenticatorConfigBuilder()
                .setCodeDigits(digits)
                // 将 code_interval（单位：秒）转换为 毫秒
                .setTimeStepSizeInMillis(codeIntervalSeconds * 1000L)
                .build();

        GoogleAuthenticator gAuth = new GoogleAuthenticator(config);

        // 2) 生成当前这一时刻的 TOTP
        int currentCode = gAuth.getTotpPassword(secret);
        String codeStr = String.format("%0" + digits + "d", currentCode);

        // 3) 计算剩余秒数：ttlSec
        //    当前完整步数 index = floor(nowSec / codeIntervalSeconds)
        long currentStepIndex = nowSec / codeIntervalSeconds;
        //    下一个窗口起始时间戳（秒）：
        long nextStepStartSec = (currentStepIndex + 1) * codeIntervalSeconds;
        //    剩余秒数
        long ttlSec = nextStepStartSec - nowSec;
        if (ttlSec < 0) {
            ttlSec = 0;
        }

        // 4) 把 code 与 ttl 放到 DTO 里
        EastsCloudControlCodeGetDto dto = new EastsCloudControlCodeGetDto();
        dto.setCode(codeStr);
        dto.setTtl(ttlSec);
        resp.put(appname, dto);
        return codeStr;
    }
    public Boolean changePassword(String username,String oldPassword,String newPassword){
        String sqlGet = "SELECT `password` FROM `user` WHERE `username` = ?";
        try {
            String storedHash = jdbcTemplate.queryForObject(sqlGet, new Object[]{username}, String.class);
            if (!passwordEncoder.matches(oldPassword, storedHash)) {
                // 验证失败
                return false;
            }
        } catch (EmptyResultDataAccessException e) {
            // 用户不存在
            return false;
        }
        String sqlUpdate = "UPDATE `user` SET `password` = ? WHERE `username` = ?";
        jdbcTemplate.update(sqlUpdate, passwordEncoder.encode(newPassword), username);
        return true;
    }
    public String getLevelByUserName(String username){
        String sqlGet = "SELECT `level` FROM `user` WHERE `username` = ?";
        String level;
        try {
            level = jdbcTemplate.queryForObject(sqlGet, new Object[]{username}, String.class);
        } catch (EmptyResultDataAccessException e) {
            // 用户不存在
            return null;
        }
        return level;
    }
    public static String decodePassword(String encoded) {
        byte[] decoded = Base64.getDecoder().decode(encoded);
        return new String(decoded, StandardCharsets.UTF_8);
    }

    public String login(String username, String password) throws Exception {
        password = decodePassword(password);

        String sqlGet = "SELECT `password` FROM `user` WHERE `username` = ?";
        String storedHash;
        try {
            storedHash = jdbcTemplate.queryForObject(sqlGet, new Object[]{username}, String.class);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }

        if (!passwordEncoder.matches(password, storedHash)) {
            return null;
        }

        return refreshToken(username);
    }

    public String refreshToken(String username) {
        String token = UUID.randomUUID().toString();
        String cleanupSql = "DELETE FROM `token` WHERE `username` = ?";
        jdbcTemplate.update(cleanupSql, username);

        String sqlToken = "INSERT INTO `token` (`token`, `username`, `create_time`) VALUES (?, ?, ?)";
        jdbcTemplate.update(sqlToken, token, username, DateTime.now());
        return token;
    }

    /**
     * 将实体转换为 DTO
     */
    private EastsCloudControlCodeDto toDto(EastsCloudControlCode entity) {
        EastsCloudControlCodeDto dto = new EastsCloudControlCodeDto();
        BeanUtils.copyProperties(entity, dto);
        return dto;
    }

    public void register(String username, String rawPassword) {
        String hashed = passwordEncoder.encode(rawPassword);
        String sql = "INSERT INTO user (username, password, level, create_time) VALUES (?, ?, ?, ?)";
        jdbcTemplate.update(sql, username, hashed, "1", DateTime.now());
    }
}