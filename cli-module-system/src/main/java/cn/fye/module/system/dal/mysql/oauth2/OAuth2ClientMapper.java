package cn.fye.module.system.dal.mysql.oauth2;

import cn.fye.framework.common.pojo.PageResult;
import cn.fye.framework.mybatis.core.mapper.BaseMapperX;
import cn.fye.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.fye.module.system.controller.admin.oauth2.vo.client.OAuth2ClientPageReqVO;
import cn.fye.module.system.dal.dataobject.oauth2.OAuth2ClientDO;
import org.apache.ibatis.annotations.Mapper;


/**
 * OAuth2 客户端 Mapper
 *
 * @author 开源
 */
@Mapper
public interface OAuth2ClientMapper extends BaseMapperX<OAuth2ClientDO> {

    default PageResult<OAuth2ClientDO> selectPage(OAuth2ClientPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<OAuth2ClientDO>()
                .likeIfPresent(OAuth2ClientDO::getName, reqVO.getName())
                .eqIfPresent(OAuth2ClientDO::getStatus, reqVO.getStatus())
                .orderByDesc(OAuth2ClientDO::getId));
    }

    default OAuth2ClientDO selectByClientId(String clientId) {
        return selectOne(OAuth2ClientDO::getClientId, clientId);
    }

}
