package cn.fye.module.system.api.logger;

import cn.fye.framework.common.pojo.PageResult;
import cn.fye.framework.common.util.object.BeanUtils;
import cn.fye.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import cn.fye.module.system.api.logger.dto.OperateLogPageReqDTO;
import cn.fye.module.system.api.logger.dto.OperateLogRespDTO;
import cn.fye.module.system.dal.dataobject.logger.OperateLogDO;
import cn.fye.module.system.service.logger.OperateLogService;
import com.fhs.core.trans.anno.TransMethodResult;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

/**
 * 操作日志 API 实现类
 *
 * @author 开源
 */
@Service
@Validated
public class OperateLogApiImpl implements OperateLogApi {

    @Resource
    private OperateLogService operateLogService;

    @Override
    public void createOperateLog(OperateLogCreateReqDTO createReqDTO) {
        operateLogService.createOperateLog(createReqDTO);
    }

    @Override
    @TransMethodResult
    public PageResult<OperateLogRespDTO> getOperateLogPage(OperateLogPageReqDTO pageReqDTO) {
        PageResult<OperateLogDO> operateLogPage = operateLogService.getOperateLogPage(pageReqDTO);
        return BeanUtils.toBean(operateLogPage, OperateLogRespDTO.class);
    }

}
