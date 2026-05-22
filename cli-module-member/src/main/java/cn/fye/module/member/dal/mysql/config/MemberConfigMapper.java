package cn.fye.module.member.dal.mysql.config;

import cn.fye.framework.mybatis.core.mapper.BaseMapperX;
import cn.fye.module.member.dal.dataobject.config.MemberConfigDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 积分设置 Mapper
 *
 * @author QingX
 */
@Mapper
public interface MemberConfigMapper extends BaseMapperX<MemberConfigDO> {
}
