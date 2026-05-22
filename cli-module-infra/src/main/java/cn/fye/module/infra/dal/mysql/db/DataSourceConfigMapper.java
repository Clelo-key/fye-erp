package cn.fye.module.infra.dal.mysql.db;

import cn.fye.framework.mybatis.core.mapper.BaseMapperX;
import cn.fye.module.infra.dal.dataobject.db.DataSourceConfigDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据源配置 Mapper
 *
 * @author 开源
 */
@Mapper
public interface DataSourceConfigMapper extends BaseMapperX<DataSourceConfigDO> {
}
