package site.eastscloud.eastscloudplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import site.eastscloud.eastscloudplatform.entity.EastsCloudControlCode;
import org.apache.ibatis.annotations.Mapper;

/**
 * control_code_info 表的 Mapper
 */
@Mapper
public interface EastsCloudControlMapper extends BaseMapper<EastsCloudControlCode> {
    // 如果以后有自定义查询，也可以在这里声明方法签名
}