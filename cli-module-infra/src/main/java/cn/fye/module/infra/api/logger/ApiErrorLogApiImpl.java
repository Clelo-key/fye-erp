package cn.fye.module.infra.api.logger;

import cn.fye.framework.common.biz.infra.logger.ApiErrorLogCommonApi;
import cn.fye.framework.common.biz.infra.logger.dto.ApiErrorLogCreateReqDTO;
import cn.fye.module.infra.service.logger.ApiErrorLogService;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.annotation.Resource;

/**
 * API 访问日志的 API 接口
 *
 * @author 开源
 */
@Service
@Validated
public class ApiErrorLogApiImpl implements ApiErrorLogCommonApi {

    @Resource
    private ApiErrorLogService apiErrorLogService;

    @Override
    public void createApiErrorLog(ApiErrorLogCreateReqDTO createDTO) {
        apiErrorLogService.createApiErrorLog(createDTO);
    }

}
