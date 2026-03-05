package site.eastscloud.eastscloudplatform.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
public class AuthUtil {

    private final JdbcTemplate jdbcTemplate;

    public AuthUtil(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String getUsernameFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.split(" ")[1];
        return verifyToken(token);
    }

    /**
     * token valid for 2 hours
     */
    public String verifyToken(String token) {
        String sql = "SELECT username, create_time FROM token WHERE token = ?";
        Map<String, Object> row;
        try {
            row = jdbcTemplate.queryForMap(sql, token);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }

        String username = (String) row.get("username");
        Object timeObj = row.get("create_time");

        if (timeObj == null) {
            log.warn("Token [{}] record has null create_time", token);
            return null;
        }

        LocalDateTime createdAt;
        if (timeObj instanceof LocalDateTime) {
            createdAt = (LocalDateTime) timeObj;
        } else if (timeObj instanceof Timestamp) {
            createdAt = ((Timestamp) timeObj).toLocalDateTime();
        } else {
            log.error("Unexpected type for create_time: {}", timeObj.getClass());
            return null;
        }

        long hours = Duration.between(createdAt, LocalDateTime.now()).toHours();
        if (hours < 2) {
            return username;
        } else {
            log.info("Token [{}] expired: created {} hours ago", token, hours);
            return null;
        }
    }
}
