package cn.fye.module.infra.dal.mysql.file;

import cn.fye.framework.common.pojo.PageResult;
import cn.fye.framework.mybatis.core.mapper.BaseMapperX;
import cn.fye.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.fye.module.infra.controller.admin.file.vo.file.FilePageReqVO;
import cn.fye.module.infra.dal.dataobject.file.FileDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文件操作 Mapper
 *
 * @author 开源
 */
@Mapper
public interface FileMapper extends BaseMapperX<FileDO> {

    default PageResult<FileDO> selectPage(FilePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<FileDO>()
                .likeIfPresent(FileDO::getPath, reqVO.getPath())
                .likeIfPresent(FileDO::getType, reqVO.getType())
                .betweenIfPresent(FileDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(FileDO::getId));
    }

}
