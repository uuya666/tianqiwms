package org.jeecg.modules.wms.waybill.sf.service;

/**
 * @author Mr.M
 * @version 1.0
 * @description 顺丰接口服务码标准（本机最小实现，替代 SF-CSIM-EXPRESS-SDK 中的同名接口）
 * @date 2025/7/14 20:32
 */
public interface IServiceCodeStandard {

    /**
     * 获取接口服务码
     */
    String getServiceCode();
}
