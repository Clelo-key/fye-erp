package cn.fye.module.system.dal.dataobject.token;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author: Fly
 * @CreateTime: 2026-03-03
 * @Version: 1.0
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryAddressDo {
    String id;
    String name;
    String district;
    String adCode;
    String location;
    String address;
    String typeCode;
}
