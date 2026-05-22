package cn.fye.module.erp.controller.admin.stock.vo.warehouse;

import cn.idev.excel.annotation.ExcelProperty;
import cn.fye.framework.common.enums.CommonStatusEnum;
import cn.fye.framework.common.validation.InEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 仓库新增/修改 Request VO")
@Data
public class ErpWarehouseSaveReqVO {

    @Schema(description = "仓库编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "11614")
    private Long id;

    @Schema(description = "仓库名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "李四")
    @NotEmpty(message = "仓库名称不能为空")
    private String name;

    @Schema(description = "仓库地址", example = "阿坝师范学院")
    private String address;

    @Schema(description = "仓库纬度", requiredMode = Schema.RequiredMode.REQUIRED, example = "30.931491")
    @ExcelProperty("仓库纬度")
    @Digits(integer = 3, fraction = 6, message = "经纬度最多保留6位小数，整数部分最多3位")
    private double latitude;

    @Schema(description = "仓库经度", requiredMode = Schema.RequiredMode.REQUIRED, example = "103.421506")
    @ExcelProperty("仓库经度")
    @Digits(integer = 3, fraction = 6, message = "经纬度最多保留6位小数，整数部分最多3位")
    private double longitude;
    
    @Schema(description = "排序", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @NotNull(message = "排序不能为空")
    private Long sort;

    @Schema(description = "备注", example = "随便")
    private String remark;

    @Schema(description = "负责人", example = "芋头")
    private String principal;

    @Schema(description = "仓储费，单位：元", example = "13973")
    private BigDecimal warehousePrice;

    @Schema(description = "搬运费，单位：元", example = "9903")
    private BigDecimal truckagePrice;

    @Schema(description = "开启状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "2")
    @NotNull(message = "开启状态不能为空")
    @InEnum(CommonStatusEnum.class)
    private Integer status;

}